# LLM-Based Automated Refactoring Pipeline

This pipeline uses Large Language Models (OpenAI/Gemini) to automatically detect design smells in Java code and generate refactoring suggestions as GitHub Pull Requests.

## Features

- **Design Smell Detection**: Automatically scans Java files for common code smells
- **LLM-Powered Refactoring**: Uses GPT-4/Gemini to generate refactored code
- **Automated PR Creation**: Creates detailed Pull Requests with before/after comparisons
- **Large File Handling**: Intelligent chunking for files exceeding context limits

## Installation

```bash
cd refactoring_pipeline
pip install -r requirements.txt
```

## Configuration

Create a `.env` file or set environment variables:

```bash
export OPENAI_API_KEY="sk-..."          # Required if using OpenAI
export GEMINI_API_KEY="..."             # Required if using Gemini
export GITHUB_TOKEN="ghp_..."           # Required for PR creation
export GITHUB_REPO="owner/repo"         # Target repository
export LLM_PROVIDER="openai"            # 'openai' or 'gemini'
```

## Usage

### Dry Run (No PR Created)
```bash
python main.py --dry-run
```

### Scan Specific File
```bash
python main.py --file path/to/File.java --dry-run
```

### Full Pipeline Run
```bash
python main.py
```

### Scheduled Runs (GitHub Actions)
The pipeline can be triggered automatically via the included GitHub Actions workflow.

## Design Smells Detected

| Smell | Description | Threshold |
|-------|-------------|-----------|
| Long Method | Method exceeds LOC limit | 50 lines |
| Large Class | Too many methods/fields | 20 methods or 15 fields |
| Long Parameter List | Too many parameters | 5 parameters |
| God Class | Excessive responsibilities | 500 LOC + 30 methods |
| Feature Envy | Uses external classes excessively | 5+ external calls |
| Data Class | Only getters/setters | Auto-detected |

## Output

The pipeline generates:
1. `smell_report.json` - Detected design smells
2. `refactoring_suggestions.md` - LLM-generated suggestions
3. GitHub Pull Request (unless `--dry-run`)
