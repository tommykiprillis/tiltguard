package com.tiltguard.api.intervention;

import com.tiltguard.api.domain.RiskBand;
import java.util.List;

/**
 * The outcome of the intervention engine for one scored session: the tier, a supportive
 * headline and messages, the actions to offer, and the behavioural signals that triggered
 * them.
 */
public record Intervention(
        RiskBand band,
        InterventionTier tier,
        String headline,
        List<String> messages,
        List<InterventionAction> actions,
        List<String> signals
) {
}
