import os

from app.main import create_app

app = create_app()
app.run(host=os.getenv("FLASK_HOST", "0.0.0.0"), port=int(os.getenv("FLASK_PORT", "8000")))
