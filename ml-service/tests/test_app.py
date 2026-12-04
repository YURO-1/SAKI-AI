import sys
from pathlib import Path

from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app import app


client = TestClient(app)


def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_revenue_prediction():
    response = client.post("/predict/revenue-tier", json=prediction_payload())
    assert response.status_code == 200
    body = response.json()
    assert body["predicted_tier"] in {"Low", "Medium", "High"}
    assert set(body["probabilities"]) == {"Low", "Medium", "High"}
    assert "does not predict" in body["limitation"]


def test_combined_assessment_returns_all_existing_evidence():
    response = client.post("/assessment", json=prediction_payload())

    assert response.status_code == 200
    body = response.json()
    assert body["revenuePrediction"]["predicted_tier"] in {"Low", "Medium", "High"}
    assert body["constraints"]["scope"] == "Nairobi"
    assert body["constraints"]["sector"] == "Retail trade"
    assert body["constraints"]["indicators"]
    assert body["benchmark"]["median_monthly_revenue_ksh"] == 19500.0


def test_invalid_prediction_is_rejected():
    response = client.post(
        "/predict/revenue-tier",
        json={
            "sector_group": "Retail trade",
            "premises_group": "Commercial premises",
            "registered": 2,
            "main_buyer_code": 4,
            "capital_source_code": 1,
            "initial_capital_ksh": 150000,
            "founding_employees": 2,
        },
    )
    assert response.status_code == 422


def prediction_payload():
    return {
        "sector_group": "Retail trade",
        "premises_group": "Commercial premises",
        "registered": 1,
        "main_buyer_code": 4,
        "capital_source_code": 1,
        "initial_capital_ksh": 150000,
        "founding_employees": 2,
    }


def test_constraints():
    response = client.get(
        "/constraints",
        params={"scope": "Nairobi", "sector": "Retail trade"},
    )
    assert response.status_code == 200
    assert response.json()["indicators"]


def test_constraints_with_missing_evidence_returns_null_values():
    response = client.get(
        "/constraints",
        params={"scope": "Nairobi", "sector": "Personal services"},
    )
    assert response.status_code == 200
    no_data = next(
        indicator
        for indicator in response.json()["indicators"]
        if indicator["status"] == "no WBES data"
    )
    assert no_data["risk_share"] is None


def test_benchmark():
    response = client.get("/benchmarks", params={"sector": "Retail trade"})
    assert response.status_code == 200
    assert response.json()["median_monthly_revenue_ksh"] == 19500.0
