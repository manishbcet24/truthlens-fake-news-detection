"""Load immutable local model artifacts once during service startup."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import joblib


def load_model(classifier_path: str, vectorizer_path: str, metadata_path: str) -> dict[str, Any]:
    classifier_file = Path(classifier_path)
    vectorizer_file = Path(vectorizer_path)
    metadata_file = Path(metadata_path)
    if not all(path.is_file() for path in (classifier_file, vectorizer_file, metadata_file)):
        raise FileNotFoundError("One or more trained model artifacts are missing.")

    classifier = joblib.load(classifier_file)
    vectorizer = joblib.load(vectorizer_file)
    metadata = json.loads(metadata_file.read_text(encoding="utf-8"))
    classes = set(getattr(classifier, "classes_", []))
    if classes != {"REAL", "FAKE"}:
        raise ValueError("Model artifact has unsupported class labels.")
    version = metadata.get("model_version")
    if not isinstance(version, str) or not version:
        raise ValueError("Model metadata does not contain a model version.")
    return {"classifier": classifier, "vectorizer": vectorizer, "metadata": metadata}
