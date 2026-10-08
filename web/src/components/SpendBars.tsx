import { formatMoney } from "../format";
import type { SpendLine } from "../spend";

type SpendBarsProps = {
  lines: SpendLine[];
  empty: string;
};

export function SpendBars({ lines, empty }: SpendBarsProps) {
  if (lines.length === 0) {
    return <p className="muted">{empty}</p>;
  }
  return (
    <ul className="spend-bars">
      {lines.map((line) => (
        <li key={line.categoryId}>
          <div className="spend-meta">
            <span>{line.categoryName}</span>
            <span className="money expense">
              {formatMoney(line.amount)} · %{line.percent}
            </span>
          </div>
          <div className="spend-track">
            <span className="spend-fill" style={{ width: Math.min(line.percent, 100) + "%" }} />
          </div>
        </li>
      ))}
    </ul>
  );
}
