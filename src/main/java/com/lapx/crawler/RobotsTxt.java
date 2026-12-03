package com.lapx.crawler;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Minimal robots.txt support (RFC 9309): picks the group for our user-agent token (or "*"), then the
 * longest matching Allow/Disallow rule decides; on a tie Allow wins. Supports '*' and '$' wildcards.
 */
public final class RobotsTxt {

    private record Rule(boolean allow, Pattern pattern, int length) {}

    private final List<Rule> rules;
    private final long crawlDelayMs;

    private RobotsTxt(List<Rule> rules, long crawlDelayMs) {
        this.rules = rules;
        this.crawlDelayMs = crawlDelayMs;
    }

    public static RobotsTxt allowAll() {
        return new RobotsTxt(List.of(), 0);
    }

    public static RobotsTxt disallowAll() {
        return new RobotsTxt(List.of(new Rule(false, Pattern.compile("^/"), 1)), 0);
    }

    public static RobotsTxt parse(String content, String agentToken) {
        String agent = agentToken.toLowerCase(Locale.ROOT);
        List<Rule> specific = new ArrayList<>(), wildcard = new ArrayList<>();
        long delaySpecific = -1, delayWildcard = -1;
        boolean specificFound = false;

        List<String> groupAgents = new ArrayList<>();
        boolean lastWasAgent = false;
        for (String raw : content.split("\\R")) {
            String line = raw.replaceAll("#.*", "").trim();
            int colon = line.indexOf(':');
            if (colon < 0) continue;
            String key = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).trim();

            if (key.equals("user-agent")) {
                if (!lastWasAgent) groupAgents = new ArrayList<>();   // a new group starts
                groupAgents.add(value.toLowerCase(Locale.ROOT));
                lastWasAgent = true;
                continue;
            }
            lastWasAgent = false;
            boolean forUs = groupAgents.stream().anyMatch(a -> !a.equals("*") && agent.contains(a));
            boolean forAll = groupAgents.contains("*");
            if (!forUs && !forAll) continue;

            if (key.equals("allow") || key.equals("disallow")) {
                if (value.isEmpty()) continue;   // "Disallow:" (empty) = allow everything
                Rule r = new Rule(key.equals("allow"), toRegex(value), value.length());
                if (forUs) { specific.add(r); specificFound = true; } else wildcard.add(r);
            } else if (key.equals("crawl-delay")) {
                try {
                    long ms = (long) (Double.parseDouble(value) * 1000);
                    if (forUs) delaySpecific = ms; else delayWildcard = ms;
                } catch (NumberFormatException ignored) { }
            }
        }
        return specificFound
                ? new RobotsTxt(specific, Math.max(delaySpecific, 0))
                : new RobotsTxt(wildcard, Math.max(delayWildcard, 0));
    }

    /** @param pathAndQuery e.g. "/en/98/windows-laptops?page=2" */
    public boolean isAllowed(String pathAndQuery) {
        Rule best = null;
        for (Rule r : rules) {
            if (r.pattern().matcher(pathAndQuery).lookingAt()) {
                if (best == null || r.length() > best.length() || (r.length() == best.length() && r.allow())) best = r;
            }
        }
        return best == null || best.allow();
    }

    public long crawlDelayMs() {
        return crawlDelayMs;
    }

    private static Pattern toRegex(String rule) {
        boolean anchored = rule.endsWith("$");
        String body = anchored ? rule.substring(0, rule.length() - 1) : rule;
        StringBuilder sb = new StringBuilder("^");
        for (String part : body.split("\\*", -1)) {
            if (sb.length() > 1) sb.append(".*");
            sb.append(Pattern.quote(part));
        }
        if (anchored) sb.append("$");
        return Pattern.compile(sb.toString());
    }
}
