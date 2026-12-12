from pathlib import Path

import matplotlib

matplotlib.use("Agg")  # save charts to files, no window needed
import matplotlib.pyplot as plt
import pandas as pd

from training.dataset import DATA_PATH

REPORTS = Path(__file__).resolve().parents[1] / "reports"


def main() -> None:
    df = pd.read_csv(DATA_PATH)
    print(f"Rows: {len(df)} | sessions: {df['session_key'].nunique()} | drivers: {df['driver_number'].nunique()}")
    print("\nLaps per compound:")
    print(df["compound"].value_counts())
    print("\nSummary:")
    print(df[["tyre_age", "track_temperature", "pace_delta"]].describe().round(3))

    REPORTS.mkdir(exist_ok=True)
    fig, ax = plt.subplots(figsize=(8, 5))
    for compound, group in df.groupby("compound"):
        stats = group.groupby("tyre_age")["pace_delta"].agg(["mean", "count"])
        stats = stats[stats["count"] >= 5]  # ignore ages with too few laps
        ax.plot(stats.index, stats["mean"], marker="o", label=compound)
    ax.axhline(0, color="gray", linewidth=0.8)
    ax.set_xlabel("Tyre age (laps)")
    ax.set_ylabel("Pace vs driver median (seconds)")
    ax.set_title("Tyre degradation by compound")
    ax.legend()
    out = REPORTS / "degradation_by_compound.png"
    fig.savefig(out, dpi=150, bbox_inches="tight")
    plt.close(fig)
    print(f"\nChart saved: {out}")


if __name__ == "__main__":
    main()