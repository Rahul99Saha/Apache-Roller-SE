"""
Context Management Module.
Handles large files that exceed LLM context windows.
"""

import re
from typing import List, Dict, Any, Optional, Tuple
from dataclasses import dataclass

try:
    import tiktoken
    TIKTOKEN_AVAILABLE = True
except ImportError:
    TIKTOKEN_AVAILABLE = False

try:
    import javalang
    JAVALANG_AVAILABLE = True
except ImportError:
    JAVALANG_AVAILABLE = False

from config import PipelineConfig, ContextConfig


@dataclass
class CodeChunk:
    """Represents a chunk of code for LLM processing."""
    content: str
    start_line: int
    end_line: int
    chunk_type: str  # "full", "class_header", "method", "imports"
    context: str     # Additional context for this chunk
    token_count: int


@dataclass
class FileContext:
    """Full context information for a file."""
    file_path: str
    package_name: str
    imports: List[str]
    class_name: str
    class_signature: str
    method_signatures: List[str]
    total_tokens: int
    chunks: List[CodeChunk]


class ContextManager:
    """Manages context for large file processing with LLMs."""
    
    def __init__(self, config: PipelineConfig):
        self.config = config
        self.ctx_config = config.context
        
        # Initialize tokenizer
        if TIKTOKEN_AVAILABLE:
            try:
                self.tokenizer = tiktoken.encoding_for_model("gpt-4")
            except:
                self.tokenizer = tiktoken.get_encoding("cl100k_base")
        else:
            self.tokenizer = None
    
    def count_tokens(self, text: str) -> int:
        """Count tokens in text."""
        if self.tokenizer:
            return len(self.tokenizer.encode(text))
        # Fallback: estimate ~4 chars per token
        return len(text) // 4
    
    def prepare_context(self, file_path: str, target_location: Optional[Dict] = None) -> FileContext:
        """Prepare context for a file, chunking if necessary."""
        with open(file_path, 'r', encoding='utf-8', errors='ignore') as f:
            source = f.read()
        
        lines = source.split('\n')
        total_tokens = self.count_tokens(source)
        
        # Extract file metadata
        package_name = self._extract_package(source)
        imports = self._extract_imports(source)
        class_info = self._extract_class_info(source)
        method_signatures = self._extract_method_signatures(source)
        
        # Determine chunking strategy
        if total_tokens <= self.ctx_config.max_tokens_small:
            # Small file: send entire content
            chunks = [CodeChunk(
                content=source,
                start_line=1,
                end_line=len(lines),
                chunk_type="full",
                context="",
                token_count=total_tokens
            )]
        elif total_tokens <= self.ctx_config.max_tokens_medium:
            # Medium file: summarize non-target areas
            chunks = self._create_summarized_chunks(source, lines, target_location)
        else:
            # Large file: use AST-based chunking
            chunks = self._create_ast_chunks(source, lines, target_location)
        
        return FileContext(
            file_path=file_path,
            package_name=package_name,
            imports=imports,
            class_name=class_info.get('name', ''),
            class_signature=class_info.get('signature', ''),
            method_signatures=method_signatures,
            total_tokens=total_tokens,
            chunks=chunks
        )
    
    def build_llm_prompt_context(self, context: FileContext, smell_info: Dict) -> str:
        """Build context string for LLM prompt."""
        parts = []
        
        # Add file metadata
        parts.append(f"// File: {context.file_path}")
        if context.package_name:
            parts.append(f"// Package: {context.package_name}")
        parts.append("")
        
        # Add imports if configured
        if self.ctx_config.include_imports and context.imports:
            parts.append("// === IMPORTS ===")
            parts.extend(context.imports[:20])  # Limit imports
            if len(context.imports) > 20:
                parts.append(f"// ... and {len(context.imports) - 20} more imports")
            parts.append("")
        
        # Add class signature if configured
        if self.ctx_config.include_class_signatures and context.class_signature:
            parts.append("// === CLASS ===")
            parts.append(context.class_signature)
            parts.append("")
        
        # Add method signatures if configured
        if self.ctx_config.include_method_signatures and context.method_signatures:
            parts.append("// === METHOD SIGNATURES ===")
            for sig in context.method_signatures[:30]:  # Limit signatures
                parts.append(f"// {sig}")
            parts.append("")
        
        # Add the relevant code chunks
        parts.append("// === TARGET CODE ===")
        for chunk in context.chunks:
            if chunk.context:
                parts.append(f"// {chunk.context}")
            parts.append(chunk.content)
            parts.append("")
        
        return '\n'.join(parts)
    
    def _extract_package(self, source: str) -> str:
        """Extract package declaration."""
        match = re.search(r'package\s+([\w.]+)\s*;', source)
        return match.group(1) if match else ""
    
    def _extract_imports(self, source: str) -> List[str]:
        """Extract import statements."""
        return re.findall(r'^import\s+[^;]+;', source, re.MULTILINE)
    
    def _extract_class_info(self, source: str) -> Dict[str, str]:
        """Extract class name and signature."""
        # Match class declaration
        pattern = r'((?:public\s+)?(?:abstract\s+)?(?:final\s+)?class\s+(\w+)(?:\s+extends\s+\w+)?(?:\s+implements\s+[\w\s,]+)?)\s*\{'
        match = re.search(pattern, source)
        if match:
            return {
                'signature': match.group(1),
                'name': match.group(2)
            }
        return {}
    
    def _extract_method_signatures(self, source: str) -> List[str]:
        """Extract method signatures from source."""
        signatures = []
        pattern = r'((?:public|private|protected)\s+(?:static\s+)?(?:final\s+)?(?:synchronized\s+)?(?:\w+(?:<[^>]+>)?)\s+\w+\s*\([^)]*\))'
        for match in re.finditer(pattern, source):
            signatures.append(match.group(1))
        return signatures
    
    def _create_summarized_chunks(self, source: str, lines: List[str], target_location: Optional[Dict]) -> List[CodeChunk]:
        """Create chunks with summarized non-target areas."""
        chunks = []
        
        # Always include imports and class header
        header_end = self._find_class_body_start(source)
        header = source[:header_end] if header_end else '\n'.join(lines[:30])
        chunks.append(CodeChunk(
            content=header,
            start_line=1,
            end_line=header.count('\n') + 1,
            chunk_type="class_header",
            context="File header with imports and class declaration",
            token_count=self.count_tokens(header)
        ))
        
        # If target location specified, include that area with context
        if target_location:
            start = max(1, target_location.get('start_line', 1) - 10)
            end = min(len(lines), target_location.get('end_line', len(lines)) + 10)
            target_content = '\n'.join(lines[start-1:end])
            chunks.append(CodeChunk(
                content=target_content,
                start_line=start,
                end_line=end,
                chunk_type="method",
                context=f"Target area for refactoring (lines {start}-{end})",
                token_count=self.count_tokens(target_content)
            ))
        else:
            # Include full file if no specific target
            chunks[0] = CodeChunk(
                content=source,
                start_line=1,
                end_line=len(lines),
                chunk_type="full",
                context="Full file content",
                token_count=self.count_tokens(source)
            )
        
        return chunks
    
    def _create_ast_chunks(self, source: str, lines: List[str], target_location: Optional[Dict]) -> List[CodeChunk]:
        """Create chunks based on AST structure for large files."""
        chunks = []
        
        if not JAVALANG_AVAILABLE:
            return self._create_line_based_chunks(source, lines, target_location)
        
        try:
            tree = javalang.parse.parse(source)
        except:
            return self._create_line_based_chunks(source, lines, target_location)
        
        # Find the header (package, imports, class declaration)
        header_lines = []
        for i, line in enumerate(lines):
            header_lines.append(line)
            if re.match(r'\s*(public\s+)?(abstract\s+)?class\s+', line):
                # Include opening brace line
                if '{' not in line and i + 1 < len(lines):
                    header_lines.append(lines[i + 1])
                break
        
        header = '\n'.join(header_lines)
        chunks.append(CodeChunk(
            content=header,
            start_line=1,
            end_line=len(header_lines),
            chunk_type="class_header",
            context="Package, imports, and class declaration",
            token_count=self.count_tokens(header)
        ))
        
        # Extract methods and chunk them
        method_chunks = []
        for path, node in tree.filter(javalang.tree.MethodDeclaration):
            if node.position:
                method_start = node.position.line
                method_end = self._find_method_end(lines, method_start)
                method_content = '\n'.join(lines[method_start-1:method_end])
                
                method_chunks.append({
                    'name': node.name,
                    'start': method_start,
                    'end': method_end,
                    'content': method_content,
                    'tokens': self.count_tokens(method_content)
                })
        
        # Prioritize target location if specified
        if target_location:
            target_start = target_location.get('start_line', 0)
            target_end = target_location.get('end_line', 0)
            
            # Find methods that overlap with target
            for mc in method_chunks:
                if (mc['start'] <= target_end and mc['end'] >= target_start):
                    chunks.append(CodeChunk(
                        content=mc['content'],
                        start_line=mc['start'],
                        end_line=mc['end'],
                        chunk_type="method",
                        context=f"Target method: {mc['name']}",
                        token_count=mc['tokens']
                    ))
        else:
            # Include largest methods (most likely to have smells)
            method_chunks.sort(key=lambda x: x['tokens'], reverse=True)
            remaining_tokens = self.ctx_config.max_tokens_medium - chunks[0].token_count
            
            for mc in method_chunks:
                if mc['tokens'] <= remaining_tokens:
                    chunks.append(CodeChunk(
                        content=mc['content'],
                        start_line=mc['start'],
                        end_line=mc['end'],
                        chunk_type="method",
                        context=f"Method: {mc['name']} ({mc['tokens']} tokens)",
                        token_count=mc['tokens']
                    ))
                    remaining_tokens -= mc['tokens']
                
                if remaining_tokens < 500:  # Leave some buffer
                    break
        
        return chunks
    
    def _create_line_based_chunks(self, source: str, lines: List[str], target_location: Optional[Dict]) -> List[CodeChunk]:
        """Fallback: Create chunks based on line count."""
        chunks = []
        chunk_size = 100  # lines per chunk
        overlap = self.ctx_config.chunk_overlap_lines
        
        i = 0
        while i < len(lines):
            end = min(i + chunk_size, len(lines))
            chunk_content = '\n'.join(lines[i:end])
            
            chunks.append(CodeChunk(
                content=chunk_content,
                start_line=i + 1,
                end_line=end,
                chunk_type="lines",
                context=f"Lines {i+1} to {end}",
                token_count=self.count_tokens(chunk_content)
            ))
            
            i = end - overlap
            if i >= len(lines) - overlap:
                break
        
        return chunks
    
    def _find_class_body_start(self, source: str) -> int:
        """Find position where class body starts."""
        match = re.search(r'class\s+\w+[^{]*\{', source)
        return match.end() if match else 0
    
    def _find_method_end(self, lines: List[str], start_line: int) -> int:
        """Find the end line of a method."""
        brace_count = 0
        in_method = False
        
        for i in range(start_line - 1, len(lines)):
            line = lines[i]
            # Skip strings and comments for accurate brace counting
            for char in line:
                if char == '{':
                    brace_count += 1
                    in_method = True
                elif char == '}':
                    brace_count -= 1
                    if in_method and brace_count == 0:
                        return i + 1
        
        return min(start_line + 100, len(lines))


def get_context_summary(context: FileContext) -> str:
    """Get a human-readable summary of file context."""
    return f"""
File: {context.file_path}
Package: {context.package_name}
Class: {context.class_name}
Total tokens: {context.total_tokens}
Imports: {len(context.imports)}
Methods: {len(context.method_signatures)}
Chunks: {len(context.chunks)}
"""
