import urllib.request
import urllib.parse
import json
import time
import subprocess
import sys
import os

PORT = 8080
BASE_URL = f"http://127.0.0.1:{PORT}"

def run_tests():
    print(f"[*] Starting local server test suite on {BASE_URL}...")
    server_process = subprocess.Popen(
        [sys.executable, "server.py"],
        cwd=os.path.join(os.path.dirname(__file__)),
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE
    )

    time.sleep(2)
    passed = 0
    total = 0

    def check(name, condition, details=""):
        nonlocal passed, total
        total += 1
        if condition:
            passed += 1
            print(f"  [PASS] {name} {details}")
        else:
            print(f"  [FAIL] {name} {details}")

    try:
        # 1. Landing Page
        req = urllib.request.Request(f"{BASE_URL}/index.html")
        with urllib.request.urlopen(req, timeout=5) as res:
            check("GET /index.html (Landing Page)", res.status == 200, f"Status: {res.status}")

        # 2. Phase 1 Login Page
        req = urllib.request.Request(f"{BASE_URL}/phase1/html/login.html")
        with urllib.request.urlopen(req, timeout=5) as res:
            check("GET /phase1/html/login.html (Phase 1 UI)", res.status == 200)

        # 3. Phase 2 Login Authentication (Servlet endpoint)
        login_data = json.dumps({"email": "alex@devlog.app", "password": "password123"}).encode('utf-8')
        req = urllib.request.Request(f"{BASE_URL}/LoginServlet", data=login_data, headers={'Content-Type': 'application/json'})
        with urllib.request.urlopen(req, timeout=5) as res:
            body = json.loads(res.read().decode('utf-8'))
            check("POST /LoginServlet (Phase 2 & 3 Auth)", body.get('success') is True, f"User: {body.get('user', {}).get('email')}")

        # 4. Phase 2 Connect Platform
        connect_data = json.dumps({"platform": "leetcode", "handle": "testuser", "action": "connect"}).encode('utf-8')
        req = urllib.request.Request(f"{BASE_URL}/ConnectPlatformServlet", data=connect_data, headers={'Content-Type': 'application/json'})
        with urllib.request.urlopen(req, timeout=5) as res:
            body = json.loads(res.read().decode('utf-8'))
            check("POST /ConnectPlatformServlet (Phase 2 External API Sync)", body.get('success') is True, f"Total: {body.get('total')}")

        # 5. Phase 2 Log Practice Session
        session_data = json.dumps({
            "source": "leetcode",
            "sessionDate": "2026-10-14",
            "minutes": 45,
            "problemsSolved": 2,
            "easyCount": 1,
            "mediumCount": 1,
            "hardCount": 0,
            "topicTags": "binary-search, trees",
            "notes": "Automated verification test entry"
        }).encode('utf-8')
        req = urllib.request.Request(f"{BASE_URL}/LogSessionServlet", data=session_data, headers={'Content-Type': 'application/json'})
        with urllib.request.urlopen(req, timeout=5) as res:
            body = json.loads(res.read().decode('utf-8'))
            check("POST /LogSessionServlet (Phase 2 Persistence & Validation)", body.get('success') is True, f"Session ID: {body.get('sessionId')}")

        # 6. Phase 4 Stats & Aggregations
        req = urllib.request.Request(f"{BASE_URL}/StatsServlet", headers={'Accept': 'application/json'})
        with urllib.request.urlopen(req, timeout=5) as res:
            body = json.loads(res.read().decode('utf-8'))
            totals = body.get('totals', {})
            check("GET /StatsServlet (Phase 4 Data Aggregation)", body.get('success') is True, f"{totals.get('totalHours')}h / {totals.get('totalProblems')} problems")

        # 7. Phase 4 Filter Sessions
        req = urllib.request.Request(f"{BASE_URL}/FilterSessionsServlet?source=leetcode")
        with urllib.request.urlopen(req, timeout=5) as res:
            body = json.loads(res.read().decode('utf-8'))
            count = body.get('count', 0)
            check("GET /FilterSessionsServlet (Phase 4 Filtering)", body.get('success') is True, f"Count: {count} matches")

        # 8. Phase 4 HTML Summary Page
        req = urllib.request.Request(f"{BASE_URL}/summary", headers={'Accept': 'text/html'})
        with urllib.request.urlopen(req, timeout=5) as res:
            html = res.read().decode('utf-8')
            check("GET /summary (Phase 4 HTML Performance Summary)", "Practice Performance Summary" in html and res.status == 200)

        # 9. Phase 1-4 Interactive Visual Consoles
        for path, title in [
            ("/phase2/client-server-flow.html", "Phase 2 Flow Console"),
            ("/phase3/data-handling-flow.html", "Phase 3 Data Handling Flow"),
            ("/phase4/data-processing-flow.html", "Phase 4 Data Processing Flow"),
            ("/database-viewer.html", "Database Viewer Console"),
            ("/phases.html", "Phases Catalog")
        ]:
            req = urllib.request.Request(f"{BASE_URL}{path}")
            with urllib.request.urlopen(req, timeout=5) as res:
                check(f"GET {path} ({title})", res.status == 200)

    finally:
        server_process.terminate()
        server_process.wait(timeout=3)

    print("\n" + "="*50)
    print(f" Verification Complete: {passed}/{total} Tests Passed!")
    print("="*50)
    return passed == total

if __name__ == "__main__":
    success = run_tests()
    sys.exit(0 if success else 1)
