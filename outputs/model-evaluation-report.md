# TruthLens Model Evaluation Report

**Evaluation date:** 2026-12-16 (UTC)  
**Selected model:** Logistic Regression with TF-IDF word n-grams  
**Model version:** `truthlens-v1-e1342597b196`  
**Report status:** Results from an executed training run

## Dataset and preparation

The run used `fauxNeuz/RealFakeNews` at revision `8deba33`, accessed 2026-12-16, under the dataset card's **CC BY-NC-SA 4.0** academic/non-commercial terms. The card lists 108,032 English samples and warns of possible label errors and source, topic and cultural bias. It says not to use this as an automated fact-checker for critical decisions. The card does not give detailed item-level provenance or a fact-check adjudication protocol.

After dropping empty rows and rows exceeding TruthLens's 5,000-character input limit, normalizing labels, removing exact duplicate texts and excluding texts with conflicting labels, **98,200** rows remained: 57,297 `REAL`, 40,903 `FAKE`. The full source CSV SHA-256 is `e1342597b1966ef7342136407b2d34f08b4d9fe2f01d0bab167b1cede08a59ee`.

The data was stratified into 68,740 training (70%), 14,730 validation (15%) and 14,730 test (15%) rows using random seed 42. Preprocessing used NLTK's English tokenizer and Snowball stemmer, stripped markup and URL/email strings, and preserved negation. TF-IDF word unigrams and bigrams were fitted only on the training set.

## Candidate comparison

Candidates were selected by validation macro F1. Logistic Regression won; the test split was evaluated once using that selected candidate.

| Validation metric | Logistic Regression | Random Forest |
|---|---:|---:|
| Accuracy | 0.9562 | 0.9549 |
| Macro precision | 0.9584 | 0.9569 |
| Macro recall | 0.9517 | 0.9505 |
| Macro F1 | 0.9546 | 0.9533 |

## Selected model: held-out test results

| Metric | Result |
|---|---:|
| Accuracy | 0.9540 |
| Macro precision | 0.9556 |
| Macro recall | 0.9497 |
| Macro F1 | 0.9524 |
| Weighted F1 | 0.9538 |

| Class | Precision | Recall | F1 | Support |
|---|---:|---:|---:|---:|
| FAKE | 0.9636 | 0.9244 | 0.9436 | 6,136 |
| REAL | 0.9475 | 0.9751 | 0.9611 | 8,594 |

Confusion matrix (rows = actual, columns = predicted; order `FAKE`, `REAL`):

|  | Predicted FAKE | Predicted REAL |
|---|---:|---:|
| Actual FAKE | 5,672 | 464 |
| Actual REAL | 214 | 8,380 |

## Interpretation and limitations

These are reproducible metrics for this held-out random split of this dataset. They do **not** establish real-world performance on current news or unseen publishers. Exact duplicate removal does not prevent source/topic/time leakage across a random split, the source card identifies possible label error and bias, and there was no external dataset evaluation. The model's `predict_proba` output has not been calibration-validated and must not be presented as factual certainty. TruthLens should describe the output as a classifier prediction and encourage independent verification.

The dataset and derived artifacts are for the approved academic, non-commercial project scope. Review the [dataset card](https://huggingface.co/datasets/fauxNeuz/RealFakeNews) and [CC BY-NC-SA 4.0 terms](https://creativecommons.org/licenses/by-nc-sa/4.0/) before reuse, redistribution or any commercial deployment. Cite: `fauxNeuz/RealFakeNews`, Hugging Face Datasets, revision `8deba33`, accessed 2026-12-16.

Detailed machine-readable results are in `ml-service/artifacts/evaluation.json`; trained classifier/vectorizer files are local artifacts and are not committed.
