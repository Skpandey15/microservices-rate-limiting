import json  # postman collection builder

col = {
  "info": {
    "name": "Rate Limiting Tests - micro-lab",
    "_postman_id": "rate-limit-microlab-2026",
    "description": "Resilience4j + Traefik rate limiting tests\n\nSETUP (run once):\n1. In WSL: kubectl port-forward deployment/api-gateway 9090:8080\n2. Run folder '1. Setup' top to bottom\n3. Token auto-saves to {{token}} after Login",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "variable": [
    {"key": "BASE_URL",       "value": "http://localhost:9090", "type": "string"},
    {"key": "token",          "value": "",                      "type": "string"},
    {"key": "test_email",     "value": "ratelimit@test.com",    "type": "string"},
    {"key": "test_password",  "value": "Test@1234",             "type": "string"}
  ],
  "item": [

    # ── 1. Setup ──────────────────────────────────────────────────────
    {
      "name": "1. Setup",
      "item": [
        {
          "name": "Health Check",
          "request": {
            "method": "GET",
            "url": {"raw": "{{BASE_URL}}/actuator/health",
                   "host": ["{{BASE_URL}}"], "path": ["actuator","health"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Gateway is UP', () => {",
            "    pm.response.to.have.status(200);",
            "    pm.expect(pm.response.json().status).to.eql('UP');",
            "});"
          ]}}]
        },
        {
          "name": "Register User",
          "request": {
            "method": "POST",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {
              "mode": "raw",
              "raw": '{\n    "email": "{{test_email}}",\n    "password": "{{test_password}}",\n    "name": "Test User"\n}'
            },
            "url": {"raw": "{{BASE_URL}}/api/auth/register",
                   "host": ["{{BASE_URL}}"], "path": ["api","auth","register"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Register succeeds or user already exists', () => {",
            "    pm.expect([200, 400]).to.include(pm.response.code);",
            "});",
            "",
            "// If register also returns a token, save it",
            "const j = pm.response.json();",
            "const tok = j.data && j.data.accessToken;",
            "if (tok) {",
            "    pm.collectionVariables.set('token', tok);",
            "    console.log('Token saved from register response');",
            "}"
          ]}}]
        },
        {
          "name": "Login and Save Token",
          "request": {
            "method": "POST",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {
              "mode": "raw",
              "raw": '{\n    "email": "{{test_email}}",\n    "password": "{{test_password}}"\n}'
            },
            "url": {"raw": "{{BASE_URL}}/api/auth/login",
                   "host": ["{{BASE_URL}}"], "path": ["api","auth","login"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Login returns 200', () => pm.response.to.have.status(200));",
            "",
            "const j = pm.response.json();",
            "const tok = j.data && j.data.accessToken;",
            "",
            "if (tok) {",
            "    pm.collectionVariables.set('token', tok);",
            "    console.log('Token saved:', tok.substring(0, 40) + '...');",
            "    pm.test('Token saved to collection variable', () => {",
            "        pm.expect(tok).to.be.a('string').and.not.empty;",
            "    });",
            "} else {",
            "    console.warn('Token not found. Full response:', JSON.stringify(j));",
            "    pm.test('Token extraction failed - check response structure', () => {",
            "        pm.expect.fail('data.accessToken not found in response');",
            "    });",
            "}"
          ]}}]
        }
      ]
    },

    # ── 2. Basic Rate Limit Checks ────────────────────────────────────
    {
      "name": "2. Basic Rate Limit Checks",
      "item": [
        {
          "name": "Single Request - Should Pass (not 429)",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary",
                   "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Single request is NOT rate limited (not 429)', () => {",
            "    pm.expect(pm.response.code).to.not.eql(429);",
            "});",
            "pm.test('Token is set (not empty)', () => {",
            "    pm.expect(pm.collectionVariables.get('token')).to.be.a('string').and.not.empty;",
            "});",
            "console.log('Status:', pm.response.code, '| Token set:', !!pm.collectionVariables.get('token'));"
          ]}}]
        },
        {
          "name": "Verify 429 + Rate Limit Headers",
          "request": {
            "method": "GET",
            "header": [
              {"key": "Authorization", "value": "Bearer {{token}}"},
              {"key": "X-User",        "value": "verify-headers-user"}
            ],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary",
                   "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [
            {"listen": "prerequest", "script": {"type": "text/javascript", "exec": [
              "// Exhaust the quota for 'verify-headers-user' (send 5 requests)",
              "const base = pm.collectionVariables.get('BASE_URL');",
              "const tok  = pm.collectionVariables.get('token');",
              "for (let i = 0; i < 5; i++) {",
              "    pm.sendRequest({",
              "        url: base + '/api/progress/summary',",
              "        method: 'GET',",
              "        header: [",
              "            { key: 'Authorization', value: 'Bearer ' + tok },",
              "            { key: 'X-User',        value: 'verify-headers-user' }",
              "        ]",
              "    }, (err, res) => {",
              "        console.log('Exhaust req ' + (i+1) + ':', res ? res.code() : err);",
              "    });",
              "}"
            ]}},
            {"listen": "test", "script": {"type": "text/javascript", "exec": [
              "pm.test('Rate limited request returns 429', () => {",
              "    pm.response.to.have.status(429);",
              "});",
              "pm.test('X-RateLimit-Limit header = 5', () => {",
              "    pm.expect(pm.response.headers.get('X-RateLimit-Limit')).to.eql('5');",
              "});",
              "pm.test('Retry-After header = 1', () => {",
              "    pm.expect(pm.response.headers.get('Retry-After')).to.eql('1');",
              "});",
              "console.log('429 headers:', {",
              "    limit:      pm.response.headers.get('X-RateLimit-Limit'),",
              "    retryAfter: pm.response.headers.get('Retry-After')",
              "});"
            ]}}
          ]
        },
        {
          "name": "Auth Endpoint - Exempt from Rate Limit",
          "request": {
            "method": "POST",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {
              "mode": "raw",
              "raw": '{\n    "email": "nobody@test.com",\n    "password": "wrongpassword"\n}'
            },
            "url": {"raw": "{{BASE_URL}}/api/auth/login",
                   "host": ["{{BASE_URL}}"], "path": ["api","auth","login"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('/api/auth is EXEMPT from rate limiting - never 429', () => {",
            "    pm.expect(pm.response.code).to.not.eql(429);",
            "});",
            "console.log('Auth endpoint status:', pm.response.code, '(expected 401/400, not 429)');"
          ]}}]
        }
      ]
    },

    # ── 3. Burst Test ─────────────────────────────────────────────────
    {
      "name": "3. Burst Test  [Run via Collection Runner: 10 iters, delay=0ms]",
      "description": "HOW TO RUN:\n1. Click ... next to this folder\n2. Select 'Run folder'\n3. Iterations = 10, Delay = 0 ms\n4. Expected: Requests 1-5 PASS, Requests 6-10 get 429",
      "item": [
        {
          "name": "Burst Request",
          "request": {
            "method": "GET",
            "header": [
              {"key": "Authorization", "value": "Bearer {{token}}"},
              {"key": "X-User",        "value": "burst-test-user"}
            ],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary",
                   "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "const iter = pm.info.iteration + 1;",
            "const code = pm.response.code;",
            "console.log('=== Request #' + iter + ': HTTP ' + code + ' ===');",
            "",
            "if (iter <= 5) {",
            "    pm.test('Request #' + iter + ' PASSES (under limit)', () => {",
            "        pm.expect(code).to.not.eql(429, 'Should not be rate limited yet');",
            "    });",
            "} else {",
            "    pm.test('Request #' + iter + ' is RATE LIMITED (429)', () => {",
            "        pm.expect(code).to.eql(429, 'Expected 429 but got ' + code);",
            "    });",
            "    pm.test('X-RateLimit-Limit = 5', () => {",
            "        pm.expect(pm.response.headers.get('X-RateLimit-Limit')).to.eql('5');",
            "    });",
            "    pm.test('Retry-After = 1', () => {",
            "        pm.expect(pm.response.headers.get('Retry-After')).to.eql('1');",
            "    });",
            "}"
          ]}}]
        }
      ]
    },

    # ── 4. Per-User Isolation ─────────────────────────────────────────
    {
      "name": "4. Per-User Isolation",
      "description": "alice and bob each have their own independent 5 req/s bucket.\nAlice's requests do NOT consume Bob's quota.",
      "item": [
        {
          "name": "alice - Req 1",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "alice"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript",
            "exec": ["pm.test('alice req 1 - passes (bucket has 5 permits)', () => pm.expect(pm.response.code).to.not.eql(429));"]}}]
        },
        {
          "name": "alice - Req 2",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "alice"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript",
            "exec": ["pm.test('alice req 2 - passes', () => pm.expect(pm.response.code).to.not.eql(429));"]}}]
        },
        {
          "name": "alice - Req 3",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "alice"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript",
            "exec": ["pm.test('alice req 3 - passes', () => pm.expect(pm.response.code).to.not.eql(429));"]}}]
        },
        {
          "name": "bob - Req 1  [independent bucket from alice]",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "bob"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('bob req 1 - independent bucket, NOT affected by alice requests', () => {",
            "    pm.expect(pm.response.code).to.not.eql(429);",
            "});"
          ]}}]
        },
        {
          "name": "bob - Req 2",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "bob"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript",
            "exec": ["pm.test('bob req 2 - passes', () => pm.expect(pm.response.code).to.not.eql(429));"]}}]
        },
        {
          "name": "bob - Req 3",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}, {"key": "X-User", "value": "bob"}],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary", "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript",
            "exec": ["pm.test('bob req 3 - passes', () => pm.expect(pm.response.code).to.not.eql(429));"]}}]
        }
      ]
    },

    # ── 5. Recovery ───────────────────────────────────────────────────
    {
      "name": "5. Rate Limit Recovery  [Collection Runner: 3 iters, delay=1100ms]",
      "description": "HOW TO RUN:\n1. Run folder '3. Burst Test' first to exhaust quota\n2. Run THIS folder with Collection Runner\n3. Iterations = 3, Delay = 1100 ms\n4. Each request should PASS (window resets every 1s)",
      "item": [
        {
          "name": "Recovery Request (passes after 1s window reset)",
          "request": {
            "method": "GET",
            "header": [
              {"key": "Authorization", "value": "Bearer {{token}}"},
              {"key": "X-User",        "value": "recovery-user"}
            ],
            "url": {"raw": "{{BASE_URL}}/api/progress/summary",
                   "host": ["{{BASE_URL}}"], "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "const iter = pm.info.iteration + 1;",
            "const code = pm.response.code;",
            "pm.test('Iteration #' + iter + ' passes after window reset (not 429)', () => {",
            "    pm.expect(code).to.not.eql(429);",
            "});",
            "console.log('Recovery iter #' + iter + ':', code);"
          ]}}]
        }
      ]
    },

    # ── 6. Traefik Layer ──────────────────────────────────────────────
    {
      "name": "6. Traefik Layer  [No port-forward needed, use port 8090]",
      "description": "Tests Traefik-level rate limiting (100 req/s per IP).\nDoes NOT require kubectl port-forward.\nAccess via localhost:8090 directly.",
      "item": [
        {
          "name": "Health via Traefik",
          "request": {
            "method": "GET",
            "url": {"raw": "http://localhost:8090/actuator/health",
                   "host": ["localhost"], "port": "8090", "path": ["actuator","health"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Gateway reachable via Traefik', () => {",
            "    pm.response.to.have.status(200);",
            "});",
            "pm.test('Status is UP', () => {",
            "    pm.expect(pm.response.json().status).to.eql('UP');",
            "});"
          ]}}]
        },
        {
          "name": "Single Request via Traefik",
          "request": {
            "method": "GET",
            "header": [{"key": "Authorization", "value": "Bearer {{token}}"}],
            "url": {"raw": "http://localhost:8090/api/progress/summary",
                   "host": ["localhost"], "port": "8090", "path": ["api","progress","summary"]}
          },
          "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": [
            "pm.test('Passes through Traefik (not 502)', () => {",
            "    pm.expect(pm.response.code).to.not.eql(502);",
            "});",
            "console.log('Via Traefik:', pm.response.code, '(200=ok, 401=unauth, 429=rate-limited)');"
          ]}}]
        }
      ]
    }

  ]
}

out = "/home/sunil/lab/k8s/rate-limit-tests.postman_collection.json"
with open(out, "w") as f:
    json.dump(col, f, indent=2)

# validate
with open(out) as f:
    check = json.load(f)

total_req = sum(len(folder.get("item", [])) for folder in check["item"])
print(f"Written to: {out}")
print(f"Folders : {len(check['item'])}")
print(f"Requests: {total_req}")
print("JSON valid: OK")
