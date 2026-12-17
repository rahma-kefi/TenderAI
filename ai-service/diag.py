import sys; print("python", sys.version, flush=True)
import numpy; print("numpy", numpy.__version__, flush=True)
import torch; print("torch", torch.__version__, flush=True)
from huggingface_hub import snapshot_download
p = snapshot_download("intfloat/multilingual-e5-base")
print("modèle téléchargé dans :", p, flush=True)