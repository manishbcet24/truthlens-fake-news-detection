from pathlib import Path

import pandas as pd
import pytest

from app.preprocessing import clean_text
from training.train import load_dataset, split_dataset


def test_clean_text_preserves_negation_and_normalizes_markup():
    cleaned = clean_text("<b>NOT true</b> — see https://example.com")
    assert "not" in cleaned.split()
    assert "urltoken" in cleaned.split()
    assert "<b>" not in cleaned


def test_load_dataset_rejects_unknown_labels(tmp_path: Path):
    path = tmp_path / "news.csv"
    pd.DataFrame({"text": ["story"] * 20, "label": ["unknown"] * 20}).to_csv(path, index=False)
    with pytest.raises(ValueError, match="Unexpected labels"):
        load_dataset(path)


def test_load_dataset_drops_conflicting_duplicates(tmp_path: Path):
    path = tmp_path / "news.csv"
    rows = [(f"fake story {i}", "FAKE") for i in range(12)]
    rows += [(f"real story {i}", "REAL") for i in range(12)]
    rows += [("same story conflict", "FAKE"), ("same story conflict", "REAL")]
    pd.DataFrame(rows, columns=["text", "label"]).to_csv(path, index=False)
    frame, digest = load_dataset(path)
    assert len(digest) == 64
    assert "same story conflict" not in set(frame.text)


def test_load_dataset_applies_application_text_limit(tmp_path: Path):
    path = tmp_path / "news.csv"
    rows = [(f"fake {i}", "FAKE") for i in range(10)]
    rows += [(f"real {i}", "REAL") for i in range(10)]
    rows += [("x" * 5001, "REAL")]
    pd.DataFrame(rows, columns=["text", "label"]).to_csv(path, index=False)
    frame, _ = load_dataset(path)
    assert frame.text.str.len().max() <= 5000
    assert len(frame) == 20


def test_split_is_stratified_deterministic_and_disjoint():
    frame = pd.DataFrame(
        [(f"story {label} {index}", label) for label in ("FAKE", "REAL") for index in range(200)],
        columns=["text", "label"],
    )
    first = split_dataset(frame)
    second = split_dataset(frame)
    assert [len(part) for part in first] == [280, 60, 60]
    assert [set(part.text) for part in first] == [set(part.text) for part in second]
    assert not (set(first[0].text) & set(first[1].text))
    assert not (set(first[0].text) & set(first[2].text))
    assert not (set(first[1].text) & set(first[2].text))
