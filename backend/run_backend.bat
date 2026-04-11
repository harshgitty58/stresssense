@echo off
cd /d %~dp0
echo Starting StressSense AI Backend...

set "GEMINI_API_KEY=REDACTED_GEMINI_KEY"
set "GEMINI_MODEL=models/gemini-2.5-flash"
set "SUPABASE_URL=https://illirjtiwudwybtxvvbf.supabase.co"
set "SUPABASE_KEY=REDACTED_SUPABASE_TOKEN"

.\.venv\Scripts\python.exe -m uvicorn main:app --reload --host 0.0.0.0 --port 8000
pause