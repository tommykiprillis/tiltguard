package com.tiltguard.api.intervention;

import com.tiltguard.api.domain.BettingSession;
import com.tiltguard.api.domain.RiskBand;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * The tiered intervention engine.
 *
 * <p>Maps a session's ML {@link RiskBand} plus behavioural signals to a supportive,
 * non-judgmental intervention:
 * <ul>
 *   <li><b>green</b> -&gt; monitor only;</li>
 *   <li><b>amber</b> -&gt; soft nudge plus a reality-check prompt;</li>
 *   <li><b>red</b> -&gt; deposit-limit prompt plus a cool-off suggestion (and support links).</li>
 * </ul>
 *
 * <p>The band comes from the ML service (thresholds are single-sourced in the model
 * schema); this engine never recomputes it. The behavioural signals below are separate
 * flags used only to personalise the messaging.
 */
@Service
public class InterventionService {

    // Behavioural signal thresholds (personalisation only - NOT risk-band thresholds).
    static final double LONG_SESSION_MIN = 90.0;
    static final double HEAVY_LOSS = -100.0;
    static final int LATE_NIGHT_BUCKET = 3;
    static final double CHASING = 0.60;
    static final double RISING_STAKES = 2.0;
    static final double RAPID_DEPOSITS = 2.0;
    static final double FAST_TEMPO = 4.0;

    private static final String SUPPORT_LINE =
            "Free, confidential support is always here if you want it: GamCare "
                    + "(gamcare.org.uk) or the National Gambling Helpline on 0808 8020 133.";

    /** Evaluate the intervention for a scored session. */
    public Intervention evaluate(BettingSession session) {
        RiskBand band = session.getRiskBand();
        if (band == null) {
            throw new IllegalArgumentException("Cannot build an intervention for an unscored session");
        }
        List<String> signals = detectSignals(session);
        return switch (band) {
            case GREEN -> green(signals);
            case AMBER -> amber(session, signals);
            case RED -> red(session, signals);
        };
    }

    private Intervention green(List<String> signals) {
        return new Intervention(
                RiskBand.GREEN,
                InterventionTier.MONITOR,
                "You're in control",
                List.of("Everything looks steady. Enjoy your session - we'll keep a gentle eye out."),
                List.of(InterventionAction.MONITOR),
                signals);
    }

    private Intervention amber(BettingSession s, List<String> signals) {
        List<String> messages = new ArrayList<>();
        messages.add("Just checking in - how are you feeling about your session so far?");
        messages.add("You've been playing for " + formatDuration(s.getSessionDurationMin())
                + ". A short break is always a good idea.");
        messages.add(netPositionMessage(s.getNetPosition()));
        if (s.getTimeOfDayBucket() == LATE_NIGHT_BUCKET) {
            messages.add("It's getting late - rest can help you stay in control.");
        }
        return new Intervention(
                RiskBand.AMBER,
                InterventionTier.SOFT_NUDGE,
                "A quick check-in",
                List.copyOf(messages),
                List.of(
                        InterventionAction.REALITY_CHECK,
                        InterventionAction.SESSION_TIME_REMINDER,
                        InterventionAction.NET_POSITION_REMINDER),
                signals);
    }

    private Intervention red(BettingSession s, List<String> signals) {
        List<String> messages = new ArrayList<>();
        messages.add("This has been an intense session - stepping back now is a strong, healthy choice.");
        messages.add("Consider a short cool-off. Even a little time away can help you reset.");
        messages.add("Setting a deposit limit is a simple way to stay within a budget you're comfortable with.");
        if (s.getNetPosition() <= HEAVY_LOSS) {
            messages.add("You're currently down by " + money(s.getNetPosition())
                    + " on this session - there's no need to chase it back.");
        }
        if (s.getSessionDurationMin() >= LONG_SESSION_MIN) {
            messages.add("You've been playing for " + formatDuration(s.getSessionDurationMin())
                    + ". Your wellbeing matters more than any single session.");
        }
        messages.add(SUPPORT_LINE);
        return new Intervention(
                RiskBand.RED,
                InterventionTier.HARD_INTERVENTION,
                "Let's take a breather",
                List.copyOf(messages),
                List.of(
                        InterventionAction.REALITY_CHECK,
                        InterventionAction.DEPOSIT_LIMIT_PROMPT,
                        InterventionAction.COOL_OFF_SUGGESTION,
                        InterventionAction.SUPPORT_RESOURCES),
                signals);
    }

    /** Human-readable behavioural flags used to personalise messaging. */
    List<String> detectSignals(BettingSession s) {
        List<String> signals = new ArrayList<>();
        if (s.getSessionDurationMin() >= LONG_SESSION_MIN) {
            signals.add("long session (" + formatDuration(s.getSessionDurationMin()) + ")");
        }
        if (s.getNetPosition() <= HEAVY_LOSS) {
            signals.add("down by " + money(s.getNetPosition()) + " on the session");
        }
        if (s.getTimeOfDayBucket() == LATE_NIGHT_BUCKET) {
            signals.add("late-night play");
        }
        if (s.getLossChaseScore() >= CHASING) {
            signals.add("signs of chasing losses");
        }
        if (s.getStakeEscalationRatio() >= RISING_STAKES) {
            signals.add("stakes rising through the session");
        }
        if (s.getDepositVelocity() >= RAPID_DEPOSITS) {
            signals.add("frequent deposits");
        }
        if (s.getBetsPerMin() >= FAST_TEMPO) {
            signals.add("fast bet pace");
        }
        return List.copyOf(signals);
    }

    private String netPositionMessage(double net) {
        if (net <= -1) {
            return "You're currently down by " + money(net) + " on this session - no pressure to win it back.";
        }
        if (net >= 1) {
            return "You're currently up by " + money(net) + " on this session - a good moment to consider stopping.";
        }
        return "You're roughly even on this session - a natural point to pause.";
    }

    private static String money(double v) {
        return String.valueOf(Math.round(Math.abs(v)));
    }

    private static String formatDuration(double minutes) {
        long total = Math.round(minutes);
        long h = total / 60;
        long m = total % 60;
        if (h > 0) {
            return h + "h " + m + "m";
        }
        return m + " min";
    }
}
