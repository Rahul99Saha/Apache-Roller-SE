"""
Design Smell Detection Module.
Scans Java source files for common design smells using AST parsing.
"""

import os
import re
import json
from pathlib import Path
from typing import List, Dict, Any, Optional, Set
from dataclasses import dataclass, asdict
from datetime import datetime

try:
    import javalang
    JAVALANG_AVAILABLE = True
except ImportError:
    JAVALANG_AVAILABLE = False
    print("Warning: javalang not installed. Using regex-based detection.")

from config import PipelineConfig, SmellThresholds, SMELL_TYPES


@dataclass
class SmellLocation:
    """Location of a detected smell in source code."""
    file_path: str
    start_line: int
    end_line: int
    class_name: Optional[str] = None
    method_name: Optional[str] = None


@dataclass
class DesignSmell:
    """Represents a detected design smell."""
    smell_type: str
    severity: str  # "low", "medium", "high"
    location: SmellLocation
    description: str
    metrics: Dict[str, Any]
    suggested_refactoring: List[str]
    code_snippet: Optional[str] = None


@dataclass
class SmellReport:
    """Complete report of detected design smells."""
    repository: str
    scan_timestamp: str
    total_files_scanned: int
    total_smells_found: int
    smells_by_type: Dict[str, int]
    smells: List[DesignSmell]


class SmellDetector:
    """Detects design smells in Java source code."""
    
    def __init__(self, config: PipelineConfig):
        self.config = config
        self.thresholds = config.smells
        
    def scan_repository(self, repo_path: str) -> SmellReport:
        """Scan entire repository for design smells."""
        java_files = self._find_java_files(repo_path)
        all_smells: List[DesignSmell] = []
        
        for file_path in java_files:
            if self.config.verbose:
                print(f"Scanning: {file_path}")
            
            try:
                smells = self.analyze_file(file_path)
                all_smells.extend(smells)
            except Exception as e:
                if self.config.verbose:
                    print(f"Error analyzing {file_path}: {e}")
        
        # Count smells by type
        smells_by_type = {}
        for smell in all_smells:
            smells_by_type[smell.smell_type] = smells_by_type.get(smell.smell_type, 0) + 1
        
        return SmellReport(
            repository=repo_path,
            scan_timestamp=datetime.now().isoformat(),
            total_files_scanned=len(java_files),
            total_smells_found=len(all_smells),
            smells_by_type=smells_by_type,
            smells=all_smells
        )
    
    def analyze_file(self, file_path: str) -> List[DesignSmell]:
        """Analyze a single Java file for design smells."""
        with open(file_path, 'r', encoding='utf-8', errors='ignore') as f:
            source_code = f.read()
        
        smells = []
        lines = source_code.split('\n')
        
        if JAVALANG_AVAILABLE:
            smells.extend(self._analyze_with_ast(file_path, source_code, lines))
        else:
            smells.extend(self._analyze_with_regex(file_path, source_code, lines))
        
        return smells
    
    def _find_java_files(self, repo_path: str) -> List[str]:
        """Find all Java files matching include/exclude patterns."""
        java_files = []
        
        for pattern in self.config.include_patterns:
            for path in Path(repo_path).glob(pattern):
                if path.is_file():
                    # Check exclude patterns
                    rel_path = str(path.relative_to(repo_path))
                    excluded = False
                    for exclude in self.config.exclude_patterns:
                        if Path(rel_path).match(exclude.replace("**/", "")):
                            excluded = True
                            break
                    
                    if not excluded:
                        java_files.append(str(path))
        
        return java_files[:self.config.max_files_per_run]
    
    def _analyze_with_ast(self, file_path: str, source: str, lines: List[str]) -> List[DesignSmell]:
        """Analyze file using javalang AST parsing."""
        smells = []
        
        try:
            tree = javalang.parse.parse(source)
        except javalang.parser.JavaSyntaxError:
            return self._analyze_with_regex(file_path, source, lines)
        
        # Analyze each class
        for path, node in tree.filter(javalang.tree.ClassDeclaration):
            class_smells = self._analyze_class(file_path, node, lines, source)
            smells.extend(class_smells)
        
        return smells
    
    def _analyze_class(self, file_path: str, class_node, lines: List[str], source: str) -> List[DesignSmell]:
        """Analyze a class declaration for smells."""
        smells = []
        class_name = class_node.name
        
        # Get class metrics
        methods = [m for m in class_node.body if isinstance(m, javalang.tree.MethodDeclaration)]
        fields = [f for f in class_node.body if isinstance(f, javalang.tree.FieldDeclaration)]
        
        # Check for Large Class
        if len(methods) > self.thresholds.large_class_methods or len(fields) > self.thresholds.large_class_fields:
            smells.append(DesignSmell(
                smell_type="large_class",
                severity="high" if len(methods) > self.thresholds.large_class_methods * 1.5 else "medium",
                location=SmellLocation(
                    file_path=file_path,
                    start_line=class_node.position.line if class_node.position else 1,
                    end_line=class_node.position.line if class_node.position else 1,
                    class_name=class_name
                ),
                description=f"Class '{class_name}' has {len(methods)} methods and {len(fields)} fields, exceeding thresholds.",
                metrics={"method_count": len(methods), "field_count": len(fields)},
                suggested_refactoring=["Extract Class", "Extract Subclass"]
            ))
        
        # Check for Data Class (only getters/setters)
        if self._is_data_class(methods):
            smells.append(DesignSmell(
                smell_type="data_class",
                severity="low",
                location=SmellLocation(
                    file_path=file_path,
                    start_line=class_node.position.line if class_node.position else 1,
                    end_line=class_node.position.line if class_node.position else 1,
                    class_name=class_name
                ),
                description=f"Class '{class_name}' appears to be a data class with only getters/setters.",
                metrics={"method_count": len(methods)},
                suggested_refactoring=["Move Method", "Add behavior methods"]
            ))
        
        # Analyze each method
        for method in methods:
            method_smells = self._analyze_method(file_path, class_name, method, lines, source)
            smells.extend(method_smells)
        
        # Check for God Class
        class_loc = self._estimate_class_loc(class_node, lines)
        if class_loc > self.thresholds.god_class_lines and len(methods) > self.thresholds.god_class_methods:
            smells.append(DesignSmell(
                smell_type="god_class",
                severity="high",
                location=SmellLocation(
                    file_path=file_path,
                    start_line=class_node.position.line if class_node.position else 1,
                    end_line=class_node.position.line if class_node.position else 1,
                    class_name=class_name
                ),
                description=f"Class '{class_name}' is a God Class with {class_loc} LOC and {len(methods)} methods.",
                metrics={"lines_of_code": class_loc, "method_count": len(methods)},
                suggested_refactoring=["Extract Class", "Move Method", "Move Field"]
            ))
        
        return smells
    
    def _analyze_method(self, file_path: str, class_name: str, method_node, lines: List[str], source: str) -> List[DesignSmell]:
        """Analyze a method for design smells."""
        smells = []
        method_name = method_node.name
        
        # Get method location
        start_line = method_node.position.line if method_node.position else 1
        end_line = self._estimate_method_end(method_node, lines, start_line)
        method_loc = end_line - start_line + 1
        
        # Check for Long Method
        if method_loc > self.thresholds.long_method_lines:
            code_snippet = '\n'.join(lines[start_line-1:min(start_line+10, end_line)])
            smells.append(DesignSmell(
                smell_type="long_method",
                severity="high" if method_loc > self.thresholds.long_method_lines * 2 else "medium",
                location=SmellLocation(
                    file_path=file_path,
                    start_line=start_line,
                    end_line=end_line,
                    class_name=class_name,
                    method_name=method_name
                ),
                description=f"Method '{method_name}' has {method_loc} lines, exceeding threshold of {self.thresholds.long_method_lines}.",
                metrics={"lines_of_code": method_loc},
                suggested_refactoring=["Extract Method", "Decompose Conditional"],
                code_snippet=code_snippet
            ))
        
        # Check for Long Parameter List
        params = method_node.parameters or []
        if len(params) > self.thresholds.long_parameter_list:
            smells.append(DesignSmell(
                smell_type="long_parameter_list",
                severity="medium",
                location=SmellLocation(
                    file_path=file_path,
                    start_line=start_line,
                    end_line=start_line,
                    class_name=class_name,
                    method_name=method_name
                ),
                description=f"Method '{method_name}' has {len(params)} parameters, exceeding threshold of {self.thresholds.long_parameter_list}.",
                metrics={"parameter_count": len(params)},
                suggested_refactoring=["Introduce Parameter Object", "Preserve Whole Object"]
            ))
        
        return smells
    
    def _analyze_with_regex(self, file_path: str, source: str, lines: List[str]) -> List[DesignSmell]:
        """Fallback analysis using regex patterns when AST parsing unavailable."""
        smells = []
        
        # Find classes
        class_pattern = r'(?:public\s+)?(?:abstract\s+)?class\s+(\w+)'
        for match in re.finditer(class_pattern, source):
            class_name = match.group(1)
            class_start = source[:match.start()].count('\n') + 1
            
            # Count methods in class
            method_pattern = r'(?:public|private|protected)\s+(?:static\s+)?(?:\w+)\s+(\w+)\s*\([^)]*\)\s*(?:throws\s+\w+(?:\s*,\s*\w+)*)?\s*\{'
            methods_in_class = len(re.findall(method_pattern, source[match.end():]))
            
            if methods_in_class > self.thresholds.large_class_methods:
                smells.append(DesignSmell(
                    smell_type="large_class",
                    severity="medium",
                    location=SmellLocation(
                        file_path=file_path,
                        start_line=class_start,
                        end_line=class_start,
                        class_name=class_name
                    ),
                    description=f"Class '{class_name}' has approximately {methods_in_class} methods.",
                    metrics={"method_count": methods_in_class},
                    suggested_refactoring=["Extract Class", "Extract Subclass"]
                ))
        
        # Find long methods
        method_pattern = r'(?:public|private|protected)\s+(?:static\s+)?(?:\w+(?:<[^>]+>)?)\s+(\w+)\s*\([^)]*\)\s*(?:throws\s+[^{]+)?\s*\{'
        for match in re.finditer(method_pattern, source):
            method_name = match.group(1)
            method_start = source[:match.start()].count('\n') + 1
            
            # Estimate method length by counting lines until matching brace
            method_end = self._find_closing_brace(source, match.end())
            method_loc = source[match.start():method_end].count('\n') + 1
            
            if method_loc > self.thresholds.long_method_lines:
                smells.append(DesignSmell(
                    smell_type="long_method",
                    severity="medium" if method_loc < self.thresholds.long_method_lines * 2 else "high",
                    location=SmellLocation(
                        file_path=file_path,
                        start_line=method_start,
                        end_line=method_start + method_loc,
                        method_name=method_name
                    ),
                    description=f"Method '{method_name}' has approximately {method_loc} lines.",
                    metrics={"lines_of_code": method_loc},
                    suggested_refactoring=["Extract Method", "Decompose Conditional"]
                ))
        
        return smells
    
    def _is_data_class(self, methods) -> bool:
        """Check if a class is a data class (only getters/setters)."""
        if not methods:
            return False
        
        getter_setter_count = 0
        for method in methods:
            name = method.name.lower()
            if name.startswith('get') or name.startswith('set') or name.startswith('is'):
                getter_setter_count += 1
        
        return getter_setter_count == len(methods) and len(methods) > 2
    
    def _estimate_class_loc(self, class_node, lines: List[str]) -> int:
        """Estimate lines of code in a class."""
        if not class_node.position:
            return 0
        
        start = class_node.position.line - 1
        # Simple heuristic: count lines until end of file or next class
        end = len(lines)
        return end - start
    
    def _estimate_method_end(self, method_node, lines: List[str], start_line: int) -> int:
        """Estimate the end line of a method."""
        brace_count = 0
        in_method = False
        
        for i in range(start_line - 1, len(lines)):
            line = lines[i]
            for char in line:
                if char == '{':
                    brace_count += 1
                    in_method = True
                elif char == '}':
                    brace_count -= 1
                    if in_method and brace_count == 0:
                        return i + 1
        
        return min(start_line + 50, len(lines))
    
    def _find_closing_brace(self, source: str, start_pos: int) -> int:
        """Find position of closing brace matching the one at start_pos."""
        brace_count = 1
        pos = start_pos
        
        while pos < len(source) and brace_count > 0:
            if source[pos] == '{':
                brace_count += 1
            elif source[pos] == '}':
                brace_count -= 1
            pos += 1
        
        return pos


def save_report(report: SmellReport, output_path: str):
    """Save smell report to JSON file."""
    report_dict = asdict(report)
    with open(output_path, 'w') as f:
        json.dump(report_dict, f, indent=2)


def load_report(input_path: str) -> SmellReport:
    """Load smell report from JSON file."""
    with open(input_path, 'r') as f:
        data = json.load(f)
    
    smells = [
        DesignSmell(
            smell_type=s['smell_type'],
            severity=s['severity'],
            location=SmellLocation(**s['location']),
            description=s['description'],
            metrics=s['metrics'],
            suggested_refactoring=s['suggested_refactoring'],
            code_snippet=s.get('code_snippet')
        )
        for s in data['smells']
    ]
    
    return SmellReport(
        repository=data['repository'],
        scan_timestamp=data['scan_timestamp'],
        total_files_scanned=data['total_files_scanned'],
        total_smells_found=data['total_smells_found'],
        smells_by_type=data['smells_by_type'],
        smells=smells
    )


if __name__ == "__main__":
    # Test the smell detector
    from config import get_config
    
    config = get_config()
    config.verbose = True
    config.max_files_per_run = 5
    
    detector = SmellDetector(config)
    
    # Example: Scan a repository
    import sys
    if len(sys.argv) > 1:
        repo_path = sys.argv[1]
        report = detector.scan_repository(repo_path)
        print(f"\nFound {report.total_smells_found} design smells in {report.total_files_scanned} files")
        for smell_type, count in report.smells_by_type.items():
            print(f"  - {smell_type}: {count}")
