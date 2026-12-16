# TruthLens ML Methodology

## Dataset

The academic prototype uses [`fauxNeuz/RealFakeNews`](https://huggingface.co/datasets/fauxNeuz/RealFakeNews), pinned to repository revision `8deba33` and accessed on 2026-12-16. The dataset card describes 108,032 English text samples in CSV format with `REAL` and `FAKE` labels. It states **CC BY-NC-SA 4.0** and restricts use to non-commercial research and education. Commercial use requires separate permission. The project must retain attribution and comply with share-alike terms for redistributed adaptations. See the [dataset card and its warnings](https://huggingface.co/datasets/fauxNeuz/RealFakeNews) and the [CC BY-NC-SA 4.0 legal code](https://creativecommons.org/licenses/by-nc-sa/4.0/).

The dataset card warns that labels may be imperfect, the corpus may contain source/topic/cultural bias, and the model must not be used as an automated fact-checker for critical decisions. The card does not provide detailed per-row provenance or a fact-check adjudication protocol. Treat this as a coursework benchmark, not ground truth for current events. The license and dataset provenance need review before any commercial deployment or redistribution.

## Reproducible pipeline

- CSV inputs must have `text` and `label` columns, with labels exactly `REAL` and `FAKE` (case-insensitive).
- Empty rows and entries over the application's 5,000-character input limit are discarded; exact duplicate texts are collapsed; texts with conflicting labels are excluded.
- Preprocessing uses NLTK's English `RegexpTokenizer` and `SnowballStemmer`, strips markup and URL/email content, and preserves negation.
- Stratified split: 70% training, 15% validation, 15% test, random seed 42. The fitted vectorizer sees training data only.
- Candidates: TF-IDF word unigrams/bigrams with Logistic Regression and Random Forest.
- Select the candidate with the highest validation macro F1 (Logistic Regression wins exact ties). Evaluate the selected model once on the held-out test split.
- Report accuracy, macro precision/recall/F1, weighted F1, per-class metrics, and confusion matrix. The training run writes actual results and the source CSV SHA-256 alongside versioned model/vectorizer artifacts.
- A training run against the pinned dataset was executed; observed metrics are documented in [`outputs/model-evaluation-report.md`](../outputs/model-evaluation-report.md). These are dataset-specific random-split metrics, not claims of current-news fact-checking performance. Predictions use the saved model artifacts; training never occurs in the request path.

## Known limitations

This random split can overestimate performance when near-duplicate topics, publishers or time periods appear across splits. Exact-text deduplication reduces direct duplicate leakage but is not a source-aware or time-aware evaluation. Dataset labels do not establish that arbitrary user-submitted claims are objectively true or false. The displayed classifier probability is not calibrated confidence unless a separate calibration study is performed.

## Training command

To obtain the CSV and rerun the training pipeline from `ml-service/`:

```powershell
python -m training.download_dataset
python -m training.train `
  --data data/raw/RealFakeNews.csv `
  --output artifacts `
  --dataset-id fauxNeuz/RealFakeNews `
  --revision 8deba33 `
  --license CC-BY-NC-SA-4.0 `
  --accessed-on 2026-12-16
```

Do not commit the source dataset or locally generated binary artifacts.

The selected run's results are published in [`outputs/model-evaluation-report.md`](../outputs/model-evaluation-report.md). The model version used is `truthlens-v1-e1342597b196`.
