# Bedrock AgentCore SDK Examples

This directory contains practical examples showing how to use the Bedrock AgentCore SDK for Clojure. Each example is a complete, runnable project that demonstrates different features of the SDK.

## 📁 Examples

### 1. Basic Agent (`basic-agent/`)
A simple agent that demonstrates the core functionality.

**Features:**
- Basic request/response handling
- Simple greeting functionality
- Minimal setup

**Run:**
```bash
cd examples/basic-agent
lein run
```

**Test:**
```bash
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -d '{"name": "Alice"}'
```

### 2. Memory Agent (`memory-agent/`)
An agent that uses persistent memory to remember conversations across sessions.

**Features:**
- Session-based memory storage
- Conversation history tracking
- Memory retrieval and context awareness

**Run:**
```bash
cd examples/memory-agent
lein run
```

**Test:**
```bash
# First message
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -H "X-Session-ID: session-123" \
  -d '{"prompt": "Hello, my name is Bob"}'

# Second message (will remember the first)
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -H "X-Session-ID: session-123" \
  -d '{"prompt": "Do you remember my name?"}'
```

### 3. Tools Agent (`tools-agent/`)
An agent that can execute code and browse the web using built-in tools.

**Features:**
- Code interpreter for executing code snippets
- Browser automation for web interaction
- Action-based tool routing

**Run:**
```bash
cd examples/tools-agent
lein run
```

**Test:**
```bash
# Execute code
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -d '{"action": "code", "code": "print(\"Hello from code!\")"}'

# Browse a webpage
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -d '{"action": "browse", "url": "https://example.com"}'

# Get help
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -d '{"action": "help"}'
```

### 4. Advanced Agent (`advanced-agent/`)
A comprehensive agent that combines memory, tools, and advanced logging.

**Features:**
- Memory persistence across sessions
- Code interpreter and browser tools
- Comprehensive logging with `clojure.tools.logging`
- Complex request routing and context management

**Run:**
```bash
cd examples/advanced-agent
lein run
```

**Test:**
```bash
# Send a conversational message
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -H "X-Session-ID: advanced-session-456" \
  -d '{"prompt": "Hello, I need help with some calculations"}'

# Execute code with memory
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -H "X-Session-ID: advanced-session-456" \
  -d '{"action": "code", "input": "x = 5 + 3; print(f\"Result: {x}\")"}'

# Browse with memory context
curl -X POST http://localhost:8080/invoke \
  -H "Content-Type: application/json" \
  -H "X-Session-ID: advanced-session-456" \
  -d '{"action": "browse", "input": "https://httpbin.org/json"}'
```

## 🚀 Quick Start

1. **Prerequisites:**
   - Leiningen installed (`lein --version`)
   - Java 8+ installed
   - AWS credentials configured (if using real Bedrock services)

2. **Setup (choose one option):**

   **Option A: Use relative paths (recommended for development)**
   - Examples are already configured to use `../../src` source paths
   - No additional setup needed, just run the examples!

   **Option B: Install SDK locally**
   ```bash
   # From the root of the bedrock-agentcore-sdk-clojure project
   lein install
   ```

3. **Run any example:**
   ```bash
   cd examples/[example-name]
   lein run
   ```

4. **Build uberjar for production:**
   ```bash
   cd examples/[example-name]
   lein uberjar
   java -jar target/uberjar/[example-name]-example-1.0.0-standalone.jar
   ```

## 🔧 Configuration

All examples can be configured using environment variables:

```bash
export AWS_REGION=us-east-1
export AWS_ACCESS_KEY_ID=your-access-key
export AWS_SECRET_ACCESS_KEY=your-secret-key
export BEDROCK_AGENT_PORT=8080  # Optional, defaults to 8080
```

## 📊 Request/Response Format

### Standard Request Format
```json
{
  "prompt": "Your message here",
  "action": "optional-action",
  "input": "action-specific-input",
  "name": "optional-name"
}
```

### Standard Response Format
```json
{
  "response": "Agent response",
  "timestamp": 1234567890,
  "session-id": "session-123",
  "memory-count": 5,
  "available-tools": ["code", "browser"]
}
```

## 📝 Development Notes

- Each example is a self-contained Leiningen project
- Examples use the local bedrock-agentcore dependency
- Memory is stored in-memory by default (configure for persistence in production)
- Tools execute in sandboxed environments when deployed to Bedrock AgentCore
- All examples include proper error handling and logging

## 🔍 Troubleshooting

**Port already in use:**
```bash
lsof -i :8080  # Find process using port 8080
kill -9 [PID] # Kill the process
```

**Dependency issues:**
```bash
lein clean
lein deps
lein install  # From root project directory
```

**AWS authentication:**
- Ensure AWS credentials are properly configured
- Check AWS region settings
- Verify Bedrock service availability in your region

## 📖 Next Steps

1. Start with the `basic-agent` example
2. Explore `memory-agent` to understand session persistence  
3. Try `tools-agent` to see code execution and browsing capabilities
4. Use `advanced-agent` as a template for production applications

For more information, see the main [README.md](../README.md) and the official [Bedrock AgentCore documentation](https://docs.aws.amazon.com/bedrock-agentcore/).