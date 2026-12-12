import numpy as np
import pandas as pd

from training.dataset import DATA_PATH

df = pd.read_csv(DATA_PATH)
for compound, g in df.groupby("compound"):
    slope, _ = np.polyfit(g["tyre_age"], g["pace_delta"], 1)
    print(f"{compound}: {slope:+.3f} s per lap of tyre age ({len(g)} laps)")