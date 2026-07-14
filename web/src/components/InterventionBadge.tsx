import { bandVisual, TIER_LABEL, TIER_TO_BAND, type Tier } from "../lib/bands";

interface Props {
  tier: Tier;
}

export function InterventionBadge({ tier }: Props) {
  const v = bandVisual(TIER_TO_BAND[tier]);
  return (
    <span className={`chip ${v.chip} font-medium`}>
      <span className={`h-1.5 w-1.5 rounded-full ${v.dot}`} />
      {TIER_LABEL[tier]}
    </span>
  );
}
