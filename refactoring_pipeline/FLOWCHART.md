# LLM Refactoring Pipeline - Flowchart Documentation

This document provides visual flowcharts explaining how the automated refactoring pipeline works, including the large file handling strategy.

## Table of Contents

1. [Overall Pipeline Architecture](#overall-pipeline-architecture)
2. [Smell Detection Flow](#smell-detection-flow)
3. [Large File Handling Strategy](#large-file-handling-strategy)
4. [LLM Refactoring Flow](#llm-refactoring-flow)
5. [PR Generation Flow](#pr-generation-flow)

---

## Overall Pipeline Architecture

```mermaid
flowchart TB
    subgraph Trigger["🔄 Trigger"]
        A1[Schedule/Cron]
        A2[Manual Dispatch]
        A3[GitHub Actions]
    end
    
    subgraph Phase1["📊 Phase 1: Detection"]
        B[Repository Scanner]
        C[Java File Discovery]
        D[AST Parser]
        E[Pattern Matcher]
        F[Smell Report]
    end
    
    subgraph Phase2["🤖 Phase 2: Refactoring"]
        G[Context Manager]
        H{File Size?}
        I[Direct LLM Call]
        J[Chunked Processing]
        K[OpenAI/Gemini API]
        L[Refactoring Suggestions]
    end
    
    subgraph Phase3["📝 Phase 3: PR Generation"]
        M[Diff Generator]
        N[PR Description Builder]
        O[GitHub API]
        P[Pull Request]
    end
    
    subgraph Output["📁 Output"]
        Q[smell_report.json]
        R[refactoring_suggestions.md]
        S[PR Preview/URL]
    end
    
    A1 & A2 --> A3
    A3 --> B
    B --> C --> D --> E --> F
    F --> G --> H
    H -->|Small| I
    H -->|Large| J
    I & J --> K --> L
    L --> M --> N --> O --> P
    
    F --> Q
    L --> R
    P --> S
    
    style Phase1 fill:#e1f5fe
    style Phase2 fill:#f3e5f5
    style Phase3 fill:#e8f5e9
```

---

## Smell Detection Flow

```mermaid
flowchart TD
    A[Start: Repository Path] --> B[Find Java Files]
    B --> C{Exclude Test Files?}
    C -->|Yes| D[Filter out *Test.java]
    C -->|No| E[Keep all files]
    D & E --> F[For Each File]
    
    F --> G{javalang available?}
    G -->|Yes| H[Parse AST]
    G -->|No| I[Use Regex Fallback]
    
    H --> J[Analyze Classes]
    I --> K[Pattern Matching]
    
    J --> L{Check Thresholds}
    K --> L
    
    L --> M[Long Method?<br/>LOC > 50]
    L --> N[Large Class?<br/>Methods > 20]
    L --> O[Long Params?<br/>Params > 5]
    L --> P[God Class?<br/>LOC > 500 & Methods > 30]
    L --> Q[Data Class?<br/>Only getters/setters]
    
    M & N & O & P & Q --> R{Smell Detected?}
    R -->|Yes| S[Create DesignSmell Object]
    R -->|No| T[Skip]
    
    S --> U[Add to Report]
    T --> V{More Files?}
    U --> V
    
    V -->|Yes| F
    V -->|No| W[Generate SmellReport]
    W --> X[Save to JSON]
    X --> Y[End]
    
    style A fill:#bbdefb
    style Y fill:#c8e6c9
    style S fill:#ffcdd2
```

---

## Large File Handling Strategy

This is a critical part of the pipeline that ensures files exceeding LLM context limits are processed correctly.

```mermaid
flowchart TB
    subgraph Input["📄 Input"]
        A[Java Source File]
    end
    
    subgraph TokenAnalysis["🔢 Token Analysis"]
        B[Count Tokens]
        C{Tokens?}
    end
    
    subgraph SmallFile["✅ Small File < 8K tokens"]
        D[Send Full File to LLM]
    end
    
    subgraph MediumFile["📋 Medium File 8K-32K tokens"]
        E[Extract File Header]
        F[Extract Class Signature]
        G[Extract Method Signatures]
        H[Include Target Code Only]
        I[Summarize Other Methods]
        J[Build Focused Context]
    end
    
    subgraph LargeFile["📦 Large File > 32K tokens"]
        K[AST-Based Chunking]
        L[Split at Class/Method Boundaries]
        M[Create Overlapping Chunks]
        N[Prioritize Target Location]
        O[Build Chunk Context]
    end
    
    subgraph LLMProcessing["🤖 LLM Processing"]
        P[Construct Prompt]
        Q[Call OpenAI/Gemini]
        R[Parse Response]
        S[Merge Results]
    end
    
    subgraph Output["📤 Output"]
        T[Refactoring Suggestion]
    end
    
    A --> B --> C
    C -->|< 8K| D
    C -->|8K-32K| E
    C -->|> 32K| K
    
    D --> P
    
    E --> F --> G --> H --> I --> J --> P
    
    K --> L --> M --> N --> O --> P
    
    P --> Q --> R --> S --> T
    
    style SmallFile fill:#c8e6c9
    style MediumFile fill:#fff9c4
    style LargeFile fill:#ffccbc
```

### Chunking Strategy Details

```mermaid
flowchart LR
    subgraph OriginalFile["Original Large File (2000 lines)"]
        A1[Package & Imports<br/>Lines 1-20]
        A2[Class Declaration<br/>Lines 21-25]
        A3[Fields<br/>Lines 26-50]
        A4[Method A<br/>Lines 51-150]
        A5[Method B - TARGET<br/>Lines 151-300]
        A6[Method C<br/>Lines 301-500]
        A7[Method D<br/>Lines 501-700]
        A8[Inner Classes<br/>Lines 701-2000]
    end
    
    subgraph ProcessedContext["Context Sent to LLM"]
        B1[Package & Imports<br/>FULL]
        B2[Class Declaration<br/>FULL]
        B3[Fields<br/>Signatures Only]
        B4[Method A<br/>Signature Only]
        B5[Method B - TARGET<br/>FULL CODE]
        B6[Method C<br/>Signature Only]
        B7[Summary of rest]
    end
    
    A1 --> B1
    A2 --> B2
    A3 --> B3
    A4 --> B4
    A5 --> B5
    A6 --> B6
    A7 & A8 --> B7
    
    style A5 fill:#ffcdd2,stroke:#f44336
    style B5 fill:#ffcdd2,stroke:#f44336
```

---

## LLM Refactoring Flow

```mermaid
flowchart TD
    A[DesignSmell Object] --> B[Prepare Context]
    B --> C[Build Refactoring Prompt]
    
    C --> D{LLM Provider?}
    D -->|OpenAI| E[GPT-4 API Call]
    D -->|Gemini| F[Gemini API Call]
    D -->|None| G[Mock Response]
    
    E & F --> H{Success?}
    G --> H
    
    H -->|Yes| I[Parse JSON Response]
    H -->|No| J[Retry with Backoff]
    
    J --> K{Retries Left?}
    K -->|Yes| D
    K -->|No| L[Log Error]
    
    I --> M{Valid JSON?}
    M -->|Yes| N[Extract Fields]
    M -->|No| O[Fallback Parse]
    
    N --> P[Create RefactoringSuggestion]
    O --> P
    L --> Q[Return None]
    
    P --> R[Add to Results]
    Q --> R
    
    R --> S{More Smells?}
    S -->|Yes| A
    S -->|No| T[Generate Reports]
    T --> U[End]
    
    style A fill:#bbdefb
    style U fill:#c8e6c9
```

### Prompt Structure

```mermaid
flowchart LR
    subgraph Prompt["LLM Prompt Structure"]
        direction TB
        P1["📋 System Context<br/>Expert Java refactoring assistant"]
        P2["🔍 Smell Information<br/>Type, severity, location, metrics"]
        P3["📚 Code Context<br/>File, imports, class, methods"]
        P4["💡 Suggested Techniques<br/>Extract Method, etc."]
        P5["📝 Instructions<br/>Preserve functionality, follow conventions"]
        P6["📤 Response Format<br/>JSON with specific fields"]
    end
    
    P1 --> P2 --> P3 --> P4 --> P5 --> P6
```

---

## PR Generation Flow

```mermaid
flowchart TD
    A[SmellReport + RefactoringResult] --> B[Build PR Content]
    
    B --> C[Generate Title]
    B --> D[Generate Branch Name]
    B --> E[Build PR Body]
    
    E --> F[Add Summary Table]
    E --> G[Add Smells by Type]
    E --> H[Add Detailed Suggestions]
    E --> I[Add Metrics]
    E --> J[Add Instructions]
    
    C & D & F & G & H & I & J --> K[PRContent Object]
    
    K --> L{Dry Run?}
    L -->|Yes| M[Save Preview to File]
    L -->|No| N[Connect to GitHub API]
    
    N --> O[Create Branch]
    O --> P[Create Pull Request]
    P --> Q[Add Labels]
    Q --> R[Return PR URL]
    
    M --> S[End - Preview Saved]
    R --> T[End - PR Created]
    
    style A fill:#bbdefb
    style S fill:#fff9c4
    style T fill:#c8e6c9
```

---

## Complete End-to-End Flow

```mermaid
sequenceDiagram
    participant GH as GitHub Actions
    participant Main as main.py
    participant SD as SmellDetector
    participant CM as ContextManager
    participant LLM as LLMRefactorer
    participant API as OpenAI/Gemini
    participant PR as PRGenerator
    participant Repo as GitHub Repo
    
    GH->>Main: Trigger (schedule/manual)
    Main->>SD: scan_repository(path)
    
    loop For each Java file
        SD->>SD: Parse AST
        SD->>SD: Check thresholds
        SD->>SD: Create DesignSmell
    end
    
    SD-->>Main: SmellReport
    Main->>Main: Save smell_report.json
    
    Main->>LLM: refactor_smells(report)
    
    loop For each smell
        LLM->>CM: prepare_context(file)
        CM->>CM: Count tokens
        CM->>CM: Chunk if needed
        CM-->>LLM: FileContext
        
        LLM->>LLM: Build prompt
        LLM->>API: Generate refactoring
        API-->>LLM: JSON response
        LLM->>LLM: Parse & validate
    end
    
    LLM-->>Main: RefactoringResult
    Main->>Main: Save reports
    
    Main->>PR: create_pr(report, result)
    PR->>PR: Build PR body
    
    alt Dry Run
        PR-->>Main: Preview content
    else Real Run
        PR->>Repo: Create branch
        PR->>Repo: Create PR
        Repo-->>PR: PR URL
        PR-->>Main: PR URL
    end
    
    Main->>GH: Complete
```

---

## Error Handling

```mermaid
flowchart TD
    subgraph Errors["Potential Errors"]
        E1[Parse Error]
        E2[API Rate Limit]
        E3[Token Limit Exceeded]
        E4[Invalid Response]
        E5[GitHub API Error]
    end
    
    subgraph Handling["Error Handling"]
        H1[Fallback to Regex]
        H2[Exponential Backoff]
        H3[Chunk File]
        H4[Fallback Parse]
        H5[Save PR Preview]
    end
    
    E1 --> H1
    E2 --> H2
    E3 --> H3
    E4 --> H4
    E5 --> H5
    
    H1 & H2 & H3 & H4 & H5 --> R[Resume Pipeline]
    
    style Errors fill:#ffcdd2
    style Handling fill:#c8e6c9
```

---

## Usage Examples

### Basic Usage

```bash
# Dry run on current directory
python main.py --dry-run

# Scan specific file
python main.py --file app/src/main/java/MyClass.java --dry-run

# Full pipeline with PR creation
python main.py --repo /path/to/roller
```

### GitHub Actions Trigger

```yaml
# Manual trigger with options
workflow_dispatch:
  inputs:
    dry_run: true
    max_files: 10
    provider: openai
```
