#!/usr/bin/env python3
"""
LLM Refactoring Pipeline - Main Orchestration Script.
Coordinates smell detection, LLM refactoring, and PR generation.
"""

import os
import sys
import argparse
import json
from datetime import datetime
from pathlib import Path

from config import get_config, validate_config, PipelineConfig
from smell_detector import SmellDetector, SmellReport, save_report
from context_manager import ContextManager
from llm_refactorer import LLMRefactorer, RefactoringResult, save_refactoring_result, generate_markdown_report
from pr_generator import PRGenerator, save_pr_preview


def setup_argparser() -> argparse.ArgumentParser:
    """Set up command line argument parser."""
    parser = argparse.ArgumentParser(
        description="LLM-based Automated Refactoring Pipeline",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Examples:
  # Dry run on current directory
  python main.py --dry-run
  
  # Scan specific file
  python main.py --file path/to/File.java --dry-run
  
  # Full pipeline with PR creation
  python main.py --repo /path/to/repo
  
  # Use Gemini instead of OpenAI
  python main.py --provider gemini --dry-run
"""
    )
    
    parser.add_argument(
        "--repo", "-r",
        default=".",
        help="Path to repository to scan (default: current directory)"
    )
    
    parser.add_argument(
        "--file", "-f",
        help="Scan a specific file instead of the whole repository"
    )
    
    parser.add_argument(
        "--dry-run", "-n",
        action="store_true",
        help="Run without creating actual PR (preview mode)"
    )
    
    parser.add_argument(
        "--verbose", "-v",
        action="store_true",
        help="Enable verbose output"
    )
    
    parser.add_argument(
        "--output", "-o",
        default="output",
        help="Output directory for reports (default: output)"
    )
    
    parser.add_argument(
        "--provider",
        choices=["openai", "gemini"],
        help="LLM provider to use (default: from env or openai)"
    )
    
    parser.add_argument(
        "--max-files",
        type=int,
        help="Maximum number of files to process"
    )
    
    parser.add_argument(
        "--smell-only",
        action="store_true",
        help="Only detect smells, don't generate refactoring suggestions"
    )
    
    parser.add_argument(
        "--skip-pr",
        action="store_true",
        help="Skip PR generation, only generate reports"
    )
    
    return parser


def apply_args_to_config(args: argparse.Namespace, config: PipelineConfig):
    """Apply command line arguments to configuration."""
    config.dry_run = args.dry_run
    config.verbose = args.verbose
    config.output_dir = args.output
    
    if args.provider:
        config.llm.provider = args.provider
    
    if args.max_files:
        config.max_files_per_run = args.max_files


def ensure_output_dir(output_dir: str):
    """Ensure output directory exists."""
    Path(output_dir).mkdir(parents=True, exist_ok=True)


def run_pipeline(args: argparse.Namespace) -> int:
    """Run the complete refactoring pipeline."""
    # Get configuration
    config = get_config()
    apply_args_to_config(args, config)
    
    # Validate configuration
    errors = validate_config(config)
    if errors and not config.dry_run:
        print("Configuration errors:")
        for error in errors:
            print(f"  - {error}")
        return 1
    
    # Ensure output directory exists
    ensure_output_dir(config.output_dir)
    
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    
    # ===== PHASE 1: SMELL DETECTION =====
    print("\n" + "=" * 60)
    print("PHASE 1: Design Smell Detection")
    print("=" * 60)
    
    detector = SmellDetector(config)
    
    if args.file:
        # Single file mode
        print(f"Scanning file: {args.file}")
        smells = detector.analyze_file(args.file)
        report = SmellReport(
            repository=os.path.dirname(args.file),
            scan_timestamp=datetime.now().isoformat(),
            total_files_scanned=1,
            total_smells_found=len(smells),
            smells_by_type={s.smell_type: 1 for s in smells},
            smells=smells
        )
    else:
        # Repository mode
        repo_path = os.path.abspath(args.repo)
        print(f"Scanning repository: {repo_path}")
        report = detector.scan_repository(repo_path)
    
    # Save smell report
    smell_report_path = os.path.join(config.output_dir, f"smell_report_{timestamp}.json")
    save_report(report, smell_report_path)
    
    print(f"\n✓ Found {report.total_smells_found} design smells in {report.total_files_scanned} files")
    print(f"  Report saved to: {smell_report_path}")
    
    for smell_type, count in report.smells_by_type.items():
        print(f"    - {smell_type}: {count}")
    
    if report.total_smells_found == 0:
        print("\n✓ No design smells detected. Pipeline complete.")
        return 0
    
    if args.smell_only:
        print("\n✓ Smell detection complete (--smell-only mode)")
        return 0
    
    # ===== PHASE 2: LLM REFACTORING =====
    print("\n" + "=" * 60)
    print("PHASE 2: LLM-Based Refactoring")
    print("=" * 60)
    
    refactorer = LLMRefactorer(config)
    result = refactorer.refactor_smells(report)
    
    # Save refactoring results
    refactoring_json_path = os.path.join(config.output_dir, f"refactoring_result_{timestamp}.json")
    save_refactoring_result(result, refactoring_json_path)
    
    refactoring_md_path = os.path.join(config.output_dir, f"refactoring_suggestions_{timestamp}.md")
    with open(refactoring_md_path, 'w') as f:
        f.write(generate_markdown_report(result))
    
    print(f"\n✓ Generated {result.successful_refactorings} refactoring suggestions")
    print(f"  Results saved to: {refactoring_json_path}")
    print(f"  Markdown report: {refactoring_md_path}")
    
    if result.failed_refactorings > 0:
        print(f"  ⚠ {result.failed_refactorings} refactorings failed")
    
    if args.skip_pr:
        print("\n✓ Refactoring complete (--skip-pr mode)")
        return 0
    
    # ===== PHASE 3: PR GENERATION =====
    print("\n" + "=" * 60)
    print("PHASE 3: Pull Request Generation")
    print("=" * 60)
    
    generator = PRGenerator(config)
    pr_output = generator.create_pr(report, result)
    
    if config.dry_run:
        # Save PR preview
        pr_preview_path = os.path.join(config.output_dir, f"pr_preview_{timestamp}.md")
        with open(pr_preview_path, 'w') as f:
            f.write(pr_output)
        print(f"\n✓ PR preview saved to: {pr_preview_path}")
        print("\n[DRY RUN] No actual PR was created")
    else:
        if pr_output:
            print(f"\n✓ Pull Request created: {pr_output}")
        else:
            print("\n✗ Failed to create Pull Request")
            return 1
    
    # ===== SUMMARY =====
    print("\n" + "=" * 60)
    print("Pipeline Complete")
    print("=" * 60)
    print(f"""
Summary:
  - Files scanned: {report.total_files_scanned}
  - Design smells found: {report.total_smells_found}
  - Refactoring suggestions: {result.successful_refactorings}
  - Output directory: {config.output_dir}
""")
    
    return 0


def main():
    """Main entry point."""
    parser = setup_argparser()
    args = parser.parse_args()
    
    try:
        return run_pipeline(args)
    except KeyboardInterrupt:
        print("\n\nPipeline interrupted by user")
        return 130
    except Exception as e:
        print(f"\nError: {e}")
        if args.verbose:
            import traceback
            traceback.print_exc()
        return 1


if __name__ == "__main__":
    sys.exit(main())
