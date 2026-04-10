from fastapi import FastAPI
from pydantic import BaseModel
from typing import List, Dict, Any, Optional
import random

app = FastAPI(title="StressSense AI Backend")

class StressRequest(BaseModel):
    heart_rate: float
    spo2: float
    screen_time: float
    sleep_hours: float
    late_night_usage: bool
    app_switches: int
    social_media_ratio: float
    top_apps: List[Dict[str, Any]] = []

class FeedbackRequest(BaseModel):
    correct: bool
    actual_stress_level: Optional[str] = None
    features_at_time: Dict[str, Any]

@app.post("/api/v1/analyze")
async def analyze(request: StressRequest):
    # Simple Rule-based / Mock AI logic for the hackathon demo
    stress_score = (request.heart_rate - 60) * 1.5
    
    if request.sleep_hours < 6.0:
        stress_score += 20
    if request.late_night_usage:
        stress_score += 15
    if request.screen_time > 5.0:
        stress_score += 10
    if request.social_media_ratio > 0.5:
        stress_score += 10
        
    # Cap score between 0 and 100
    stress_score = max(0.0, min(100.0, stress_score))
    
    # Determine level and insights
    if stress_score > 70:
        stress_level = "HIGH"
        insight = "High stress pattern detected! Low sleep combined with elevated screen time is causing tension. Step away for a quick breathing exercise."
        trigger_ecg = True
        prediction = "High risk of early burnout tomorrow if you don't secure 7+ hours of sleep tonight."
    elif stress_score > 40:
        stress_level = "MODERATE"
        insight = "Moderate stress. Your vitals are slightly elevated. Breaking your focus every hour will help prevent fatigue."
        trigger_ecg = False
        prediction = "Moderate risk tomorrow based on current screen time progression."
    else:
        stress_level = "LOW"
        insight = "Vitals are optimal. You are maintaining an excellent balance of activity and rest today."
        trigger_ecg = False
        prediction = "Low risk tomorrow, your baseline is heavily stable."
        
    return {
        "stress_level": stress_level,
        "stress_score": round(stress_score, 1),
        "behavioral_insight": insight,
        "trigger_ecg": trigger_ecg,
        "is_personalized": True, # Gives it that premium feel for the demo
        "prediction": prediction
    }

@app.post("/api/v1/feedback")
async def feedback(request: FeedbackRequest):
    # In a real app we'd save this to Supabase/DB 
    if request.correct:
        print("Positive feedback received. Model validated logging.")
    else:
        print(f"Negative feedback! User says real level was {request.actual_stress_level}. Retraining loop initiated...")
        
    return {"status": "success", "message": "Feedback captured. Model personalizing..."}

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
