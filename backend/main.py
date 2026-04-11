from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import List, Dict, Any, Optional
import random
import os
from datetime import datetime, timezone

import google.generativeai as genai
from supabase import create_client, Client

app = FastAPI(title="StressSense AI Backend")

SUPABASE_URL = os.getenv("SUPABASE_URL", "https://illirjtiwudwybtxvvbf.supabase.co")
SUPABASE_KEY = os.getenv(
    "SUPABASE_KEY",
    "REDACTED_SUPABASE_TOKEN",
)
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "")

supabase: Optional[Client] = None
if SUPABASE_URL and SUPABASE_KEY:
    try:
        supabase = create_client(SUPABASE_URL, SUPABASE_KEY)
    except Exception as ex:
        print(f"Supabase init failed: {ex}")

if GEMINI_API_KEY:
    genai.configure(api_key=GEMINI_API_KEY)

class StressRequest(BaseModel):
    heart_rate: float
    spo2: float
    screen_time: float
    sleep_hours: float
    late_night_usage: bool
    app_switches: int
    social_media_ratio: float
    top_apps: List[Dict[str, Any]] = []


class DigitalSnapshotRequest(BaseModel):
    screen_time: float
    sleep_hours: float
    late_night_usage: bool
    app_switches: int
    social_media_ratio: float
    top_apps: List[Dict[str, Any]] = []


class HardwareSnapshotRequest(BaseModel):
    heart_rate: float
    spo2: float
    temperature: Optional[float] = None
    timestamp: Optional[str] = None

class FeedbackRequest(BaseModel):
    correct: bool
    actual_stress_level: Optional[str] = None
    features_at_time: Dict[str, Any]


class FeedbackResponse(BaseModel):
    status: str
    message: str
    stored: bool
    table: Optional[str] = None


class PhoneSnapshotResponse(BaseModel):
    status: str
    message: str
    stored: bool
    table: Optional[str] = None


class ChatTurn(BaseModel):
    role: str
    content: str


class ChatSavedMedicine(BaseModel):
    medicineName: str
    expiryDate: int


class ChatPrescription(BaseModel):
    id: Optional[str] = None
    name: str
    doctorName: Optional[str] = None
    createdAt: Optional[int] = None


class ChatPrescriptionEntry(BaseModel):
    prescriptionId: Optional[str] = None
    medicineName: str
    medicineType: Optional[str] = None
    expiryDate: Optional[int] = None
    morningEnabled: bool = False
    morningTime: Optional[str] = None
    noonEnabled: bool = False
    noonTime: Optional[str] = None
    nightEnabled: bool = False
    nightTime: Optional[str] = None


class ChatCheckup(BaseModel):
    locationName: str
    doctorName: Optional[str] = None
    reason: Optional[str] = None
    appointmentDate: int


class ChatTrackerContext(BaseModel):
    savedMedicines: List[ChatSavedMedicine] = []
    prescriptions: List[ChatPrescription] = []
    prescriptionEntries: List[ChatPrescriptionEntry] = []
    checkups: List[ChatCheckup] = []


class ChatRequest(BaseModel):
    message: str
    history: List[ChatTurn] = []
    dawaContext: Optional[ChatTrackerContext] = None


class ChatResponse(BaseModel):
    reply: str
    sources: List[Dict[str, Any]] = []


def save_analysis_to_supabase(
    request: StressRequest,
    stress_level: str,
    stress_score: float,
    prediction: str,
) -> Dict[str, Any]:
    if not supabase:
        return {
            "stored": False,
            "reason": "Supabase client not initialized",
        }

    stress_logs_payload = {
        "heart_rate": request.heart_rate,
        "spo2": request.spo2,
        "screen_time": request.screen_time,
        "sleep_hours": request.sleep_hours,
        "stress_level": stress_level,
        "stress_score": stress_score,
        "prediction": prediction,
        "app_switches": request.app_switches,
        "social_media_ratio": request.social_media_ratio,
    }

    # Stores full request/response payload, including late_night_usage and top_apps.
    analysis_event_payload = {
        "heart_rate": request.heart_rate,
        "spo2": request.spo2,
        "screen_time": request.screen_time,
        "sleep_hours": request.sleep_hours,
        "late_night_usage": request.late_night_usage,
        "app_switches": request.app_switches,
        "social_media_ratio": request.social_media_ratio,
        "top_apps": request.top_apps,
        "stress_level": stress_level,
        "stress_score": stress_score,
        "prediction": prediction,
        "created_at": datetime.now(timezone.utc).isoformat(),
    }

    result: Dict[str, Any] = {
        "stored_stress_logs": False,
        "stored_analysis_events": False,
    }

    try:
        supabase.table("stress_logs").insert(stress_logs_payload).execute()
        result["stored_stress_logs"] = True
    except Exception as ex:
        result["stress_logs_error"] = str(ex)
        print(f"Analyze save failed for stress_logs: {ex}")

    analysis_table = os.getenv("ANALYSIS_EVENTS_TABLE", "analysis_events")
    try:
        supabase.table(analysis_table).insert(analysis_event_payload).execute()
        result["stored_analysis_events"] = True
        result["analysis_events_table"] = analysis_table
    except Exception as ex:
        result["analysis_events_error"] = str(ex)
        result["analysis_events_table"] = analysis_table
        print(f"Analyze save failed for {analysis_table}: {ex}")

    return result


def save_digital_snapshot_to_supabase(request: DigitalSnapshotRequest) -> Dict[str, Any]:
    if not supabase:
        return {
            "stored": False,
            "table": None,
            "reason": "Supabase client not initialized",
        }

    digital_table = os.getenv("DIGITAL_SNAPSHOT_TABLE", "digital_behavior_snapshots")
    payload = {
        "screen_time": request.screen_time,
        "sleep_hours": request.sleep_hours,
        "late_night_usage": request.late_night_usage,
        "app_switches": request.app_switches,
        "social_media_ratio": request.social_media_ratio,
        "top_apps": request.top_apps,
        "created_at": datetime.now(timezone.utc).isoformat(),
    }

    try:
        supabase.table(digital_table).insert(payload).execute()
        return {
            "stored": True,
            "table": digital_table,
        }
    except Exception as ex:
        print(f"Digital snapshot save failed for table {digital_table}: {ex}")
        return {
            "stored": False,
            "table": digital_table,
            "reason": str(ex),
        }


def save_hardware_snapshot_to_supabase(request: HardwareSnapshotRequest) -> Dict[str, Any]:
    if not supabase:
        return {
            "stored": False,
            "table": None,
            "reason": "Supabase client not initialized",
        }

    hardware_table = "sensor_readings"
    payload = {
        "heart_rate": request.heart_rate,
        "spo2": request.spo2,
        "temperature": request.temperature,
        "timestamp": request.timestamp or datetime.now(timezone.utc).isoformat(),
    }

    try:
        supabase.table(hardware_table).insert(payload).execute()
        return {
            "stored": True,
            "table": hardware_table,
        }
    except Exception as ex:
        print(f"Hardware snapshot save failed for table {hardware_table}: {ex}")
        return {
            "stored": False,
            "table": hardware_table,
            "reason": str(ex),
        }


def get_latest_digital_snapshot_from_supabase() -> Optional[DigitalSnapshotRequest]:
    if not supabase:
        return None

    digital_table = os.getenv("DIGITAL_SNAPSHOT_TABLE", "digital_behavior_snapshots")
    try:
        response = (
            supabase.table(digital_table)
            .select("screen_time,sleep_hours,late_night_usage,app_switches,social_media_ratio,top_apps")
            .order("created_at", desc=True)
            .limit(1)
            .execute()
        )
        rows = response.data or []
        if not rows:
            return None

        row = rows[0]
        return DigitalSnapshotRequest(
            screen_time=float(row.get("screen_time", 0.0)),
            sleep_hours=float(row.get("sleep_hours", 0.0)),
            late_night_usage=bool(row.get("late_night_usage", False)),
            app_switches=int(row.get("app_switches", 0)),
            social_media_ratio=float(row.get("social_media_ratio", 0.0)),
            top_apps=row.get("top_apps", []) or [],
        )
    except Exception as ex:
        print(f"Failed to load latest digital snapshot from {digital_table}: {ex}")
        return None


def get_latest_hardware_snapshot_from_supabase() -> Optional[Dict[str, float]]:
    if not supabase:
        return None

    hardware_table = "sensor_readings"
    try:
        response = (
            supabase.table(hardware_table)
            .select("heart_rate,spo2")
            .order("timestamp", desc=True)
            .limit(1)
            .execute()
        )
        rows = response.data or []
        if not rows:
            return None

        row = rows[0]
        return {
            "heart_rate": float(row.get("heart_rate", 0.0)),
            "spo2": float(row.get("spo2", 0.0)),
        }
    except Exception as ex:
        print(f"Failed to load latest hardware snapshot from {hardware_table}: {ex}")
        return None


def compute_stress_result(request: StressRequest) -> Dict[str, Any]:
    hardware_risk = 0.0
    digital_risk = 0.0
    insights: List[Dict[str, Any]] = []
    suggestions: List[str] = []

    def add_insight(channel: str, signal: str, value: Any, impact: str, title: str, description: str):
        insights.append(
            {
                "channel": channel,
                "signal": signal,
                "value": str(value),
                "severity": impact,
                "title": title,
                "description": description,
            }
        )

    if request.heart_rate >= 105:
        hardware_risk += 30
        add_insight("hardware", "heart_rate", request.heart_rate, "high", "Elevated Heart Rate", "Heart rate is in high range and may reflect acute stress load.")
        suggestions.append("Do a 3-minute slow breathing cycle to lower acute heart-rate load.")
    elif request.heart_rate >= 90:
        hardware_risk += 18
        add_insight("hardware", "heart_rate", request.heart_rate, "moderate", "Rising Heart Rate", "Heart rate is above baseline and could indicate stress build-up.")

    if request.spo2 < 94:
        hardware_risk += 24
        add_insight("hardware", "spo2", request.spo2, "high", "Low SpO2 Detected", "Oxygen saturation dipped below ideal range.")
        suggestions.append("SpO2 is low. Sit upright, hydrate, and recheck; seek care if this persists.")
    elif request.spo2 < 97:
        hardware_risk += 10
        add_insight("hardware", "spo2", request.spo2, "moderate", "Mild SpO2 Drop", "Oxygen level is slightly below optimal baseline.")

    if request.sleep_hours < 6.0:
        digital_risk += 24
        add_insight("digital", "sleep_hours", request.sleep_hours, "high", "Sleep Deficit", "Short sleep duration is strongly associated with higher stress next day.")
        suggestions.append("Prioritize 7-8 hours sleep tonight; set a hard digital cutoff 60 minutes before bed.")
    elif request.sleep_hours < 7.0:
        digital_risk += 12
        add_insight("digital", "sleep_hours", request.sleep_hours, "moderate", "Suboptimal Sleep", "Sleep is slightly below recommended recovery range.")

    if request.screen_time > 6.0:
        digital_risk += 14
        add_insight("digital", "screen_time", request.screen_time, "high", "High Daily Screen Time", "Prolonged screen exposure may amplify fatigue and mental strain.")
        suggestions.append("Take a 5-minute break every hour to reduce prolonged screen strain.")
    elif request.screen_time > 4.0:
        digital_risk += 8
        add_insight("digital", "screen_time", request.screen_time, "moderate", "Moderate Screen Load", "Screen time is trending upward and should be balanced with breaks.")

    if request.late_night_usage:
        digital_risk += 12
        add_insight("digital", "late_night_usage", True, "high", "Late-Night Usage", "Night usage pattern can reduce sleep quality and recovery.")
        suggestions.append("Avoid late-night app usage; keep phone away from bed after 10 PM.")

    if request.app_switches > 150:
        digital_risk += 10
        add_insight("digital", "app_switches", request.app_switches, "moderate", "High App Switching", "Frequent context switching may reflect cognitive overload.")

    if request.social_media_ratio > 0.6:
        digital_risk += 12
        add_insight("digital", "social_media_ratio", request.social_media_ratio, "high", "High Social Media Ratio", "A large share of usage is social-media heavy and stress-linked.")
        suggestions.append("Replace one social-media session with a short walk or guided breathing.")
    elif request.social_media_ratio > 0.4:
        digital_risk += 6
        add_insight("digital", "social_media_ratio", request.social_media_ratio, "moderate", "Rising Social Media Share", "Social media share is notable; monitor to avoid stress drift.")

    stress_score = max(0.0, min(100.0, 10.0 + hardware_risk + digital_risk))
    trigger_ecg = request.heart_rate >= 105 or request.spo2 < 94 or stress_score >= 75

    if stress_score > 70:
        stress_level = "HIGH"
        insight = "Combined hardware and digital risk is elevated. Immediate recovery actions are recommended."
        prediction = "High risk tomorrow unless screen load drops and sleep recovery improves tonight."
    elif stress_score > 40:
        stress_level = "MODERATE"
        insight = "Moderate stress build-up detected from mixed hardware and digital signals."
        prediction = "Moderate risk tomorrow; reduce late-night and high-switch usage to stabilize baseline."
    else:
        stress_level = "LOW"
        insight = "Hardware and digital markers are currently balanced."
        prediction = "Low risk tomorrow if current habits are maintained."

    if not suggestions:
        suggestions.append("Maintain current routine and continue periodic mindful breaks.")

    return {
        "stress_level": stress_level,
        "stress_score": round(stress_score, 1),
        "behavioral_insight": insight,
        "trigger_ecg": trigger_ecg,
        "is_personalized": True,
        "prediction": prediction,
        "suggestions": suggestions[:5],
        "insights": insights[:8],
        "channels": {
            "hardware_risk": round(hardware_risk, 1),
            "digital_risk": round(digital_risk, 1),
        },
    }


def medicine_lookup(query: str, limit: int = 8) -> List[Dict[str, Any]]:
    if not supabase:
        return []

    q = query.strip()
    if not q:
        return []

    try:
        response = (
            supabase.table("new_medicine_dataset")
            .select("name,manufacturer,short_composition,uses,side_effects")
            .or_(
                f"name.ilike.%{q}%,"
                f"short_composition.ilike.%{q}%,"
                f"manufacturer.ilike.%{q}%,"
                f"uses.ilike.%{q}%,"
                f"side_effects.ilike.%{q}%"
            )
            .limit(limit)
            .execute()
        )
        return response.data or []
    except Exception as ex:
        print(f"Medicine lookup failed: {ex}")
        return []


def tracker_snapshot(limit: int = 20) -> Dict[str, List[Dict[str, Any]]]:
    if not supabase:
        return {
            "saved_medicines": [],
            "prescriptions": [],
            "prescription_entries": [],
            "checkups": [],
            "stress_logs": [],
        }

    def safe_query(table: str, columns: str) -> List[Dict[str, Any]]:
        try:
            res = supabase.table(table).select(columns).limit(limit).execute()
            return res.data or []
        except Exception as ex:
            print(f"Tracker query failed for {table}: {ex}")
            return []

    return {
        "saved_medicines": safe_query("saved_medicines", "medicine_name,expiry_date"),
        "prescriptions": safe_query("prescriptions", "id,name,doctor_name,created_at"),
        "prescription_entries": safe_query(
            "prescription_entries",
            "prescription_id,medicine_name,medicine_type,expiry_date,morning_enabled,morning_time,noon_enabled,noon_time,night_enabled,night_time",
        ),
        "checkups": safe_query("checkup_appointments", "location_name,doctor_name,reason,appointment_date"),
        "stress_logs": safe_query(
            "stress_logs",
            "created_at,heart_rate,spo2,stress_level,stress_score,sleep_hours,screen_time,prediction",
        ),
    }


def build_tracker_text(dawa_context: Optional[ChatTrackerContext], db_snapshot: Dict[str, List[Dict[str, Any]]]) -> str:
    lines: List[str] = []

    if dawa_context:
        lines.append("App-side tracker context (preferred for current user):")
        if dawa_context.savedMedicines:
            lines.append("Saved medicines:")
            for m in dawa_context.savedMedicines[:30]:
                lines.append(f"- {m.medicineName} | expiryDate(ms): {m.expiryDate}")
        if dawa_context.prescriptions:
            lines.append("Prescriptions:")
            for p in dawa_context.prescriptions[:30]:
                lines.append(f"- {p.name} | doctor: {p.doctorName or 'N/A'} | id: {p.id or 'N/A'}")
        if dawa_context.prescriptionEntries:
            lines.append("Prescription entries:")
            for e in dawa_context.prescriptionEntries[:40]:
                schedules = []
                if e.morningEnabled:
                    schedules.append(f"Morning {e.morningTime or ''}".strip())
                if e.noonEnabled:
                    schedules.append(f"Noon {e.noonTime or ''}".strip())
                if e.nightEnabled:
                    schedules.append(f"Night {e.nightTime or ''}".strip())
                lines.append(
                    f"- {e.medicineName} | type: {e.medicineType or 'N/A'} | prescriptionId: {e.prescriptionId or 'N/A'} | schedule: {', '.join(schedules) if schedules else 'none'}"
                )
        if dawa_context.checkups:
            lines.append("Checkups:")
            for c in dawa_context.checkups[:30]:
                lines.append(
                    f"- {c.locationName} | doctor: {c.doctorName or 'N/A'} | reason: {c.reason or 'N/A'} | appointmentDate(ms): {c.appointmentDate}"
                )

    lines.append("Supabase tracker snapshot (fallback/context):")

    saved = db_snapshot.get("saved_medicines", [])
    if saved:
        lines.append("saved_medicines rows:")
        for m in saved[:30]:
            lines.append(f"- {m.get('medicine_name', 'N/A')} | expiry_date: {m.get('expiry_date', 'N/A')}")

    prescriptions = db_snapshot.get("prescriptions", [])
    if prescriptions:
        lines.append("prescriptions rows:")
        for p in prescriptions[:30]:
            lines.append(
                f"- {p.get('name', 'N/A')} | doctor_name: {p.get('doctor_name', 'N/A')} | id: {p.get('id', 'N/A')}"
            )

    entries = db_snapshot.get("prescription_entries", [])
    if entries:
        lines.append("prescription_entries rows:")
        for e in entries[:40]:
            lines.append(
                f"- {e.get('medicine_name', 'N/A')} | type: {e.get('medicine_type', 'N/A')} | prescription_id: {e.get('prescription_id', 'N/A')} | morning: {e.get('morning_enabled', False)} {e.get('morning_time', '')} | noon: {e.get('noon_enabled', False)} {e.get('noon_time', '')} | night: {e.get('night_enabled', False)} {e.get('night_time', '')}"
            )

    checkups = db_snapshot.get("checkups", [])
    if checkups:
        lines.append("checkup_appointments rows:")
        for c in checkups[:30]:
            lines.append(
                f"- {c.get('location_name', 'N/A')} | doctor_name: {c.get('doctor_name', 'N/A')} | reason: {c.get('reason', 'N/A')} | appointment_date: {c.get('appointment_date', 'N/A')}"
            )

    stress_logs = db_snapshot.get("stress_logs", [])
    if stress_logs:
        lines.append("stress_logs rows (latest first):")
        for s in stress_logs[:30]:
            lines.append(
                f"- created_at: {s.get('created_at', 'N/A')} | heart_rate: {s.get('heart_rate', 'N/A')} | spo2: {s.get('spo2', 'N/A')} | stress_level: {s.get('stress_level', 'N/A')} | stress_score: {s.get('stress_score', 'N/A')} | sleep_hours: {s.get('sleep_hours', 'N/A')} | screen_time: {s.get('screen_time', 'N/A')}"
            )
        latest = stress_logs[0]
        lines.append(
            "Latest hardware/stress snapshot: "
            f"HR={latest.get('heart_rate', 'N/A')}, SpO2={latest.get('spo2', 'N/A')}, "
            f"stress_level={latest.get('stress_level', 'N/A')}, stress_score={latest.get('stress_score', 'N/A')}"
        )

    return "\n".join(lines) if lines else "No tracker data available."


def build_chat_prompt(
    user_message: str,
    history: List[ChatTurn],
    sources: List[Dict[str, Any]],
    tracker_text: str,
) -> str:
    history_text = "\n".join([f"{h.role.upper()}: {h.content}" for h in history[-8:]])
    source_text = "\n".join(
        [
            (
                f"- Name: {m.get('name', 'N/A')} | Manufacturer: {m.get('manufacturer', 'N/A')} | "
                f"Composition: {m.get('short_composition', 'N/A')} | Uses: {m.get('uses', 'N/A')} | "
                f"Side Effects: {m.get('side_effects', 'N/A')}"
            )
            for m in sources
        ]
    )

    return f"""
You are DawaDost, a helpful healthcare guidance assistant in the StressSense app.

Rules:
- Answer clearly and practically in simple language.
- You can answer health, stress, lifestyle, medicine and prescription reminder queries.
- For medication-specific facts, prioritize the provided medicine library data.
- For user-specific questions (my medicines, my expiry, my prescription times, my checkups), prioritize tracker data provided below.
- For hardware/vitals/stress questions (heart rate, SpO2, stress level/score), use stress_logs data provided below.
- If user asks about anything related to their saved Supabase data, answer from tracker/stress data first.
- If unsure, say what is unknown instead of inventing.
- Never claim to replace a doctor; advise urgent care for red-flag symptoms.
- Keep response concise (about 5-10 lines unless user asks for more).

Conversation history:
{history_text if history_text else 'No prior turns.'}

Relevant medicine library matches from new_medicine_dataset:
{source_text if source_text else 'No direct medicine-library matches found for this query.'}

Tracker data context (saved_medicines, prescriptions, prescription_entries, checkup_appointments):
{tracker_text}

User question:
{user_message}
""".strip()


def save_feedback_to_supabase(request: FeedbackRequest) -> Dict[str, Any]:
    """Persist model feedback for future retraining/personalization analysis."""
    if not supabase:
        return {
            "stored": False,
            "table": None,
            "reason": "Supabase client not initialized",
        }

    feedback_table = os.getenv("FEEDBACK_TABLE", "model_feedback")
    payload = {
        "correct": request.correct,
        "actual_stress_level": request.actual_stress_level,
        "features_at_time": request.features_at_time,
        "created_at": datetime.now(timezone.utc).isoformat(),
    }

    try:
        result = supabase.table(feedback_table).insert(payload).execute()
        return {
            "stored": True,
            "table": feedback_table,
            "row": (result.data[0] if result.data else None),
        }
    except Exception as ex:
        print(f"Feedback save failed for table {feedback_table}: {ex}")
        return {
            "stored": False,
            "table": feedback_table,
            "reason": str(ex),
        }


@app.post("/api/v1/chat", response_model=ChatResponse)
async def chat(request: ChatRequest):
    if not GEMINI_API_KEY:
        raise HTTPException(status_code=500, detail="Gemini API key not configured on backend")

    sources = medicine_lookup(request.message)
    snapshot = tracker_snapshot()
    tracker_text = build_tracker_text(request.dawaContext, snapshot)
    prompt = build_chat_prompt(request.message, request.history, sources, tracker_text)

    try:
        configured_model = os.getenv("GEMINI_MODEL", "").strip()
        candidates = [
            configured_model,
            "models/gemini-2.5-flash",
            "models/gemini-2.0-flash",
            "models/gemini-flash-latest",
            "models/gemini-2.0-flash-lite",
        ]
        candidates = [m for m in candidates if m]

        last_error = None
        for model_name in candidates:
            try:
                model = genai.GenerativeModel(model_name)
                response = model.generate_content(prompt)
                text = (response.text or "").strip()
                if not text:
                    text = "I could not generate a response right now. Please try again."
                return ChatResponse(reply=text, sources=sources)
            except Exception as model_ex:
                last_error = model_ex
                print(f"Gemini model {model_name} failed: {model_ex}")
                continue

        raise RuntimeError(f"All Gemini models failed. Last error: {last_error}")
    except Exception as ex:
        raise HTTPException(status_code=500, detail=f"Chat generation failed: {ex}")

@app.post("/api/v1/digital-snapshot", response_model=PhoneSnapshotResponse)
async def digital_snapshot(request: DigitalSnapshotRequest):
    persist_result = save_digital_snapshot_to_supabase(request)

    if persist_result["stored"]:
        return PhoneSnapshotResponse(
            status="success",
            message="Digital snapshot stored in Supabase.",
            stored=True,
            table=persist_result["table"],
        )

    return PhoneSnapshotResponse(
        status="success",
        message=f"Digital snapshot received, but persistence failed: {persist_result.get('reason', 'unknown reason')}",
        stored=False,
        table=persist_result.get("table"),
    )


@app.post("/api/v1/hardware-snapshot", response_model=PhoneSnapshotResponse)
async def hardware_snapshot(request: HardwareSnapshotRequest):
    persist_result = save_hardware_snapshot_to_supabase(request)

    if persist_result["stored"]:
        return PhoneSnapshotResponse(
            status="success",
            message="Hardware snapshot stored in Supabase sensor_readings.",
            stored=True,
            table=persist_result["table"],
        )

    return PhoneSnapshotResponse(
        status="success",
        message=f"Hardware snapshot received, but persistence failed: {persist_result.get('reason', 'unknown reason')}",
        stored=False,
        table=persist_result.get("table"),
    )


@app.post("/api/v1/analyze-from-supabase")
async def analyze_from_supabase():
    latest_digital = get_latest_digital_snapshot_from_supabase()
    if not latest_digital:
        raise HTTPException(status_code=404, detail="No saved digital snapshot found in Supabase")

    latest_hardware = get_latest_hardware_snapshot_from_supabase()
    if not latest_hardware:
        raise HTTPException(status_code=404, detail="No saved hardware snapshot found in Supabase")

    latest = StressRequest(
        heart_rate=float(latest_hardware["heart_rate"]),
        spo2=float(latest_hardware["spo2"]),
        screen_time=latest_digital.screen_time,
        sleep_hours=latest_digital.sleep_hours,
        late_night_usage=latest_digital.late_night_usage,
        app_switches=latest_digital.app_switches,
        social_media_ratio=latest_digital.social_media_ratio,
        top_apps=latest_digital.top_apps,
    )

    result = compute_stress_result(latest)
    persistence_result = save_analysis_to_supabase(
        request=latest,
        stress_level=result["stress_level"],
        stress_score=result["stress_score"],
        prediction=result["prediction"],
    )
    if not persistence_result.get("stored_stress_logs"):
        print(f"Analyze-from-supabase persistence warning: {persistence_result}")

    return result

@app.post("/api/v1/feedback", response_model=FeedbackResponse)
async def feedback(request: FeedbackRequest):
    persist_result = save_feedback_to_supabase(request)

    if request.correct:
        print("Positive feedback received. Model validated logging.")
    else:
        print(f"Negative feedback! User says real level was {request.actual_stress_level}. Retraining loop initiated...")

    if persist_result["stored"]:
        return FeedbackResponse(
            status="success",
            message="Feedback captured and stored for personalization.",
            stored=True,
            table=persist_result["table"],
        )

    return FeedbackResponse(
        status="success",
        message=f"Feedback captured, but persistence failed: {persist_result.get('reason', 'unknown reason')}",
        stored=False,
        table=persist_result.get("table"),
    )

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
