package com.tiltguard.api.intervention;

/** The escalation tier applied to a scored session. */
public enum InterventionTier {
    /** green - no action beyond keeping an eye out. */
    MONITOR,
    /** amber - a gentle, supportive nudge and a reality check. */
    SOFT_NUDGE,
    /** red - protective prompts: deposit limit, cool-off, and support resources. */
    HARD_INTERVENTION
}
