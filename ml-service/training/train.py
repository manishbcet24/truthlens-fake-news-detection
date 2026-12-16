"""Train and compare the approved TF-IDF model candidates offline."""

from __future__ import annotations

import argparse
import hashlib
import json
from datetime import UTC, datetime
from pathlib import Path
from typing import Any

import joblib
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline

from app.preprocessing import clean_text

SEED = 42
LABELS = ("FAKE", "REAL")
MAX_TEXT_LENGTH = 5000


def load_dataset(path: Path) -> tuple[pd.DataFrame, str]:
    """Load text/label CSV and remove exact duplicate texts safely."""
    digest = hashlib.sha256(path.read_bytes()).hexdigest()
    frame = pd.read_csv(path, usecols=lambda column: column in {"text", "label"})
    if not {"text", "label"}.issubset(frame.columns):
        raise ValueError("Dataset CSV must contain 'text' and 'label' columns.")

    frame = frame.dropna(subset=["text", "label"]).copy()
    frame["text"] = frame["text"].astype(str).str.strip()
    frame["label"] = frame["label"].astype(str).str.strip().str.upper()
    frame = frame[(frame["text"].str.len() > 0) & (frame["text"].str.len() <= MAX_TEXT_LENGTH)]
    unknown = sorted(set(frame["label"]) - set(LABELS))
    if unknown:
        raise ValueError(f"Unexpected labels {unknown}; expected only {list(LABELS)}.")

    # Conflicting duplicate texts have ambiguous targets; remove them rather than
    # allowing near-identical text to leak between train and held-out splits.
    label_counts = frame.groupby("text")["label"].nunique()
    conflicts = set(label_counts[label_counts > 1].index)
    frame = frame[~frame["text"].isin(conflicts)].drop_duplicates("text")
    if frame["label"].nunique() != 2 or frame["label"].value_counts().min() < 10:
        raise ValueError("Need at least 10 examples for each REAL and FAKE class.")
    return frame.reset_index(drop=True), digest


def split_dataset(frame: pd.DataFrame) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame]:
    """Create deterministic stratified 70/15/15 train/validation/test partitions."""
    train, remaining = train_test_split(
        frame,
        test_size=0.30,
        random_state=SEED,
        stratify=frame["label"],
    )
    validation, test = train_test_split(
        remaining,
        test_size=0.50,
        random_state=SEED,
        stratify=remaining["label"],
    )
    return train, validation, test


def make_pipeline(classifier: Any) -> Pipeline:
    return Pipeline(
        [
            (
                "tfidf",
                TfidfVectorizer(
                    preprocessor=clean_text,
                    token_pattern=r"(?u)\b\w+\b",
                    ngram_range=(1, 2),
                    max_features=100_000,
                    min_df=2,
                    max_df=0.98,
                    sublinear_tf=True,
                ),
            ),
            ("classifier", classifier),
        ]
    )


def metrics_for(model: Pipeline, x: pd.Series, y: pd.Series) -> dict[str, Any]:
    predictions = model.predict(x)
    return {
        "accuracy": float(accuracy_score(y, predictions)),
        "precision_macro": float(precision_score(y, predictions, average="macro", zero_division=0)),
        "recall_macro": float(recall_score(y, predictions, average="macro", zero_division=0)),
        "f1_macro": float(f1_score(y, predictions, average="macro", zero_division=0)),
        "f1_weighted": float(f1_score(y, predictions, average="weighted", zero_division=0)),
        "class_report": classification_report(
            y, predictions, labels=list(LABELS), output_dict=True, zero_division=0
        ),
        "confusion_matrix_labels_fake_real": confusion_matrix(
            y, predictions, labels=list(LABELS)
        ).tolist(),
    }


def train_and_evaluate(
    data_path: Path,
    output_dir: Path,
    dataset_id: str,
    revision: str,
    license_name: str,
    accessed_on: str,
) -> dict[str, Any]:
    print("Loading and validating dataset…", flush=True)
    frame, dataset_sha256 = load_dataset(data_path)
    train, validation, test = split_dataset(frame)
    print(
        f"Prepared {len(frame):,} rows (train {len(train):,}, validation {len(validation):,}, test {len(test):,}).",
        flush=True,
    )

    candidates = {
        "LogisticRegression": LogisticRegression(
            max_iter=1000, class_weight="balanced", random_state=SEED
        ),
        "RandomForest": RandomForestClassifier(
            n_estimators=150,
            max_features="sqrt",
            min_samples_leaf=2,
            class_weight="balanced_subsample",
            n_jobs=-1,
            random_state=SEED,
        ),
    }

    fitted: dict[str, Pipeline] = {}
    validation_results: dict[str, dict[str, Any]] = {}
    for name, classifier in candidates.items():
        print(f"Fitting {name}…", flush=True)
        model = make_pipeline(classifier)
        model.fit(train["text"], train["label"])
        fitted[name] = model
        validation_results[name] = metrics_for(model, validation["text"], validation["label"])
        print(f"{name} validation macro F1: {validation_results[name]['f1_macro']:.4f}", flush=True)

    selected_name = max(
        validation_results,
        key=lambda name: (validation_results[name]["f1_macro"], name == "LogisticRegression"),
    )
    selected = fitted[selected_name]
    print(f"Evaluating selected {selected_name} on held-out test data…", flush=True)
    test_results = metrics_for(selected, test["text"], test["label"])

    output_dir.mkdir(parents=True, exist_ok=True)
    version = f"truthlens-v1-{dataset_sha256[:12]}"
    joblib.dump(selected.named_steps["tfidf"], output_dir / "vectorizer.joblib", compress=3)
    joblib.dump(selected.named_steps["classifier"], output_dir / "classifier.joblib", compress=3)

    evaluated_at = datetime.now(UTC).isoformat()
    report = {
        "model_version": version,
        "selected_algorithm": selected_name,
        "vectorizer": "TF-IDF word n-grams (1, 2), max_features=100000",
        "preprocessing": "NLTK RegexpTokenizer + English Snowball stemming; keep negation",
        "selection_criterion": "highest validation macro F1; Logistic Regression breaks exact ties",
        "seed": SEED,
        "split": {
            "train": len(train),
            "validation": len(validation),
            "test": len(test),
            "ratios": {"train": 0.70, "validation": 0.15, "test": 0.15},
            "stratified": True,
        },
        "class_counts": {key: int(value) for key, value in frame["label"].value_counts().items()},
        "candidate_validation_metrics": validation_results,
        "selected_test_metrics": test_results,
        "confidence_note": "predict_proba values are model probabilities and have not been calibration-validated",
        "dataset": {
            "id": dataset_id,
            "revision": revision,
            "license": license_name,
            "accessed_on": accessed_on,
            "sha256": dataset_sha256,
            "usable_rows_after_validation_and_deduplication": len(frame),
        },
        "evaluated_at": evaluated_at,
    }
    (output_dir / "evaluation.json").write_text(
        json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8"
    )
    (output_dir / "metadata.json").write_text(
        json.dumps(
            {
                "model_version": version,
                "selected_algorithm": selected_name,
                "classes": list(selected.named_steps["classifier"].classes_),
                "dataset_id": dataset_id,
                "dataset_revision": revision,
                "dataset_license": license_name,
                "dataset_sha256": dataset_sha256,
            },
            indent=2,
        ),
        encoding="utf-8",
    )
    print(f"Saved versioned model and evaluation to {output_dir}.", flush=True)
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data", type=Path, required=True, help="CSV path with text and label columns")
    parser.add_argument("--output", type=Path, default=Path("artifacts"))
    parser.add_argument("--dataset-id", required=True)
    parser.add_argument("--revision", required=True)
    parser.add_argument("--license", dest="license_name", required=True)
    parser.add_argument("--accessed-on", required=True, help="Dataset access date, YYYY-MM-DD")
    args = parser.parse_args()
    report = train_and_evaluate(
        args.data,
        args.output,
        args.dataset_id,
        args.revision,
        args.license_name,
        args.accessed_on,
    )
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
