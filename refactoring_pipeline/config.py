"""
Configuration module for the LLM Refactoring Pipeline.
Manages API keys, thresholds, and pipeline settings.
"""

import os
from dataclasses import dataclass, field
from typing import List, Optional

try:
    from dotenv import load_dotenv
    load_dotenv()
except ImportError:
    pass  # dotenv not installed, use environment variables directly


@dataclass
class SmellThresholds:
    """Configurable thresholds for design smell detection."""
    long_method_lines: int = 50
    large_class_methods: int = 20
    large_class_fields: int = 15
    long_parameter_list: int = 5
    god_class_lines: int = 500
    god_class_methods: int = 30
    feature_envy_external_calls: int = 5
    cyclomatic_complexity: int = 10


@dataclass
class LLMConfig:
    """Configuration for LLM API calls."""
    provider: str = field(default_factory=lambda: os.getenv("LLM_PROVIDER", "openai"))
    openai_api_key: Optional[str] = field(default_factory=lambda: os.getenv("OPENAI_API_KEY"))
    gemini_api_key: Optional[str] = field(default_factory=lambda: os.getenv("GEMINI_API_KEY"))
    model_name: str = field(default_factory=lambda: os.getenv("LLM_MODEL", "gpt-4"))
    max_tokens: int = 4096
    temperature: float = 0.2
    max_retries: int = 3
    retry_delay: float = 1.0


@dataclass
class GitHubConfig:
    """Configuration for GitHub API interactions."""
    token: Optional[str] = field(default_factory=lambda: os.getenv("GITHUB_TOKEN"))
    repo: str = field(default_factory=lambda: os.getenv("GITHUB_REPO", ""))
    base_branch: str = "main"
    pr_labels: List[str] = field(default_factory=lambda: ["refactoring", "automated"])


@dataclass
class ContextConfig:
    """Configuration for large file context management."""
    max_tokens_small: int = 8000      # Direct processing
    max_tokens_medium: int = 32000    # Summarized context
    chunk_overlap_lines: int = 10     # Overlap between chunks
    include_imports: bool = True
    include_class_signatures: bool = True
    include_method_signatures: bool = True


@dataclass
class PipelineConfig:
    """Main configuration for the refactoring pipeline."""
    smells: SmellThresholds = field(default_factory=SmellThresholds)
    llm: LLMConfig = field(default_factory=LLMConfig)
    github: GitHubConfig = field(default_factory=GitHubConfig)
    context: ContextConfig = field(default_factory=ContextConfig)
    
    # Pipeline settings
    max_files_per_run: int = field(default_factory=lambda: int(os.getenv("MAX_FILES_PER_RUN", "10")))
    output_dir: str = "output"
    verbose: bool = False
    dry_run: bool = False
    
    # File patterns to scan
    include_patterns: List[str] = field(default_factory=lambda: ["**/*.java"])
    exclude_patterns: List[str] = field(default_factory=lambda: [
        "**/test/**",
        "**/target/**",
        "**/build/**",
        "**/*Test.java",
        "**/*Tests.java"
    ])


# Design smell types for detection
SMELL_TYPES = [
    "long_method",
    "large_class", 
    "long_parameter_list",
    "god_class",
    "feature_envy",
    "data_class",
    "cyclic_dependency",
    "complex_method"
]

# Refactoring techniques mapped to smell types
REFACTORING_TECHNIQUES = {
    "long_method": ["Extract Method", "Replace Temp with Query", "Decompose Conditional"],
    "large_class": ["Extract Class", "Extract Subclass", "Extract Interface"],
    "long_parameter_list": ["Introduce Parameter Object", "Preserve Whole Object", "Replace Parameter with Method Call"],
    "god_class": ["Extract Class", "Move Method", "Move Field"],
    "feature_envy": ["Move Method", "Extract Method"],
    "data_class": ["Move Method", "Encapsulate Field", "Encapsulate Collection"],
    "cyclic_dependency": ["Extract Interface", "Dependency Injection", "Move Class"],
    "complex_method": ["Extract Method", "Replace Conditional with Polymorphism", "Decompose Conditional"]
}


def get_config() -> PipelineConfig:
    """Get the default pipeline configuration."""
    return PipelineConfig()


def validate_config(config: PipelineConfig) -> List[str]:
    """Validate configuration and return list of errors."""
    errors = []
    
    if config.llm.provider == "openai" and not config.llm.openai_api_key:
        errors.append("OPENAI_API_KEY is required when using OpenAI provider")
    
    if config.llm.provider == "gemini" and not config.llm.gemini_api_key:
        errors.append("GEMINI_API_KEY is required when using Gemini provider")
    
    if not config.dry_run and not config.github.token:
        errors.append("GITHUB_TOKEN is required for PR creation (use --dry-run to skip)")
    
    if not config.dry_run and not config.github.repo:
        errors.append("GITHUB_REPO is required for PR creation (use --dry-run to skip)")
    
    return errors
