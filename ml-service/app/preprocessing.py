"""Shared deterministic text normalization for training and inference."""

from __future__ import annotations

import html
import re

from nltk.stem.snowball import SnowballStemmer
from nltk.tokenize import RegexpTokenizer

_TOKENIZER = RegexpTokenizer(r"[A-Za-z]+(?:'[A-Za-z]+)?|\d+")
_STEMMER = SnowballStemmer("english")
_URL_RE = re.compile(r"(?:https?://|www\.)\S+", re.IGNORECASE)
_EMAIL_RE = re.compile(r"\b[\w.+-]+@[\w.-]+\.\w+\b")
_TAG_RE = re.compile(r"<[^>]+>")


def clean_text(value: object) -> str:
    """Decode markup, remove URLs/email addresses, tokenize and stem English text."""
    if not isinstance(value, str):
        return ""

    text = html.unescape(value).lower()
    text = _TAG_RE.sub(" ", text)
    text = _URL_RE.sub(" URLTOKEN ", text)
    text = _EMAIL_RE.sub(" EMAILTOKEN ", text)
    tokens = _TOKENIZER.tokenize(text)
    # Keep negation and other short words; they can change a claim's meaning.
    return " ".join(_STEMMER.stem(token) for token in tokens)
