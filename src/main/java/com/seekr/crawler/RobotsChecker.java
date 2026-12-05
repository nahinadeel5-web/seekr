
package com.seekr.crawler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class RobotsChecker {

    private final HttpClient httpClient;
    private final String userAgent;

    private final Map<String, RobotsPolicy> cache = new HashMap<>();

    public RobotsChecker(String userAgent) {

        this.userAgent = userAgent;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public synchronized boolean isAllowed(String pageUrl) {

        try {
            URI pageUri = URI.create(pageUrl);

            String origin = pageUri.getScheme()
                    + "://" + pageUri.getAuthority();

            RobotsPolicy policy = cache.get(origin);

            if (policy == null) {

                String robotsUrl = origin + "/robots.txt";

                System.out.println("Checking robots.txt: " + robotsUrl);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(robotsUrl))
                        .timeout(Duration.ofSeconds(5))
                        .header("User-Agent", userAgent)
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                int status = response.statusCode();

                System.out.println("robots.txt HTTP status: " + status);

                if (status == 404) {

                    policy = new RobotsPolicy("", true);

                    System.out.println(
                            "robots.txt not found. No published rules."
                    );

                } else if (status < 200 || status >= 300) {

                    policy = new RobotsPolicy("", false);

                    System.out.println(
                            "Could not retrieve robots.txt. Blocking conservatively."
                    );

                } else {

                    policy = new RobotsPolicy(response.body(), false);

                    System.out.println("robots.txt downloaded successfully.");
                }

                cache.put(origin, policy);
            }

            if (policy.allowAll) {
                return true;
            }

            if (policy.content.isEmpty()) {
                return false;
            }

            String path = pageUri.getRawPath();

            if (path == null || path.isEmpty()) {
                path = "/";
            }

            if (pageUri.getRawQuery() != null) {
                path += "?" + pageUri.getRawQuery();
            }

            boolean allowed = checkRules(policy.content, path);

            if (!allowed) {
                System.out.println(
                        "robots.txt rules disallow this path: " + path
                );
            }

            return allowed;

        } catch (IOException | InterruptedException
                 | IllegalArgumentException exception) {

            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            System.out.println(
                    "Robots checker error: "
                            + exception.getClass().getSimpleName()
                            + ": " + exception.getMessage()
            );

            return false;
        }
    }

    private boolean checkRules(String content, String path) {

        List<RuleGroup> groups = parseGroups(content);

        int bestAgentMatch = -1;
        List<Rule> applicableRules = new ArrayList<>();

        for (RuleGroup group : groups) {

            int specificity = group.getSpecificity(userAgent);

            if (specificity < 0) {
                continue;
            }

            if (specificity > bestAgentMatch) {
                bestAgentMatch = specificity;
                applicableRules.clear();
            }

            if (specificity == bestAgentMatch) {
                applicableRules.addAll(group.getRules());
            }
        }

        if (applicableRules.isEmpty()) {
            return true;
        }

        Rule bestRule = null;

        for (Rule rule : applicableRules) {

            if (!matches(rule.getPath(), path)) {
                continue;
            }

            if (bestRule == null
                    || rule.getSpecificity() > bestRule.getSpecificity()
                    || (rule.getSpecificity() == bestRule.getSpecificity()
                    && rule.isAllowed())) {

                bestRule = rule;
            }
        }

        return bestRule == null || bestRule.isAllowed();
    }

    private List<RuleGroup> parseGroups(String content) {

        List<RuleGroup> groups = new ArrayList<>();

        List<String> agents = new ArrayList<>();
        List<Rule> rules = new ArrayList<>();

        boolean hasRules = false;

        for (String line : content.split("\\R")) {

            String cleanLine = line.split("#", 2)[0].trim();

            if (cleanLine.isEmpty() || !cleanLine.contains(":")) {
                continue;
            }

            String[] parts = cleanLine.split(":", 2);

            String directive = parts[0].trim().toLowerCase();
            String value = parts[1].trim();

            if (directive.equals("user-agent")) {

                if (hasRules) {
                    groups.add(new RuleGroup(agents, rules));

                    agents = new ArrayList<>();
                    rules = new ArrayList<>();
                    hasRules = false;
                }

                agents.add(value);

            } else if (directive.equals("allow")
                    || directive.equals("disallow")) {

                hasRules = true;

                if (!value.isEmpty()) {
                    rules.add(new Rule(
                            value,
                            directive.equals("allow")
                    ));
                }
            }
        }

        if (!agents.isEmpty()) {
            groups.add(new RuleGroup(agents, rules));
        }

        return groups;
    }

    private boolean matches(String rule, String path) {

        boolean exactMatch = rule.endsWith("$");

        String patternText = exactMatch
                ? rule.substring(0, rule.length() - 1)
                : rule;

        StringBuilder regex = new StringBuilder("^");

        for (char character : patternText.toCharArray()) {

            if (character == '*') {
                regex.append(".*");
            } else {
                regex.append(Pattern.quote(
                        String.valueOf(character)
                ));
            }
        }

        if (exactMatch) {
            regex.append("$");
        }

        return Pattern.compile(regex.toString())
                .matcher(path)
                .find();
    }

    private static class Rule {

        private final String path;
        private final boolean allowed;

        public Rule(String path, boolean allowed) {
            this.path = path;
            this.allowed = allowed;
        }

        public String getPath() {
            return path;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public int getSpecificity() {

            return (int) path.chars()
                    .filter(character -> character != '*'
                            && character != '$')
                    .count();
        }
    }

    private static class RuleGroup {

        private final List<String> agents;
        private final List<Rule> rules;

        public RuleGroup(List<String> agents, List<Rule> rules) {
            this.agents = List.copyOf(agents);
            this.rules = List.copyOf(rules);
        }

        public List<Rule> getRules() {
            return rules;
        }

        public int getSpecificity(String userAgent) {

            int bestMatch = -1;

            for (String agent : agents) {

                if (agent.equals("*")) {
                    bestMatch = Math.max(bestMatch, 0);

                } else if (userAgent.toLowerCase()
                        .startsWith(agent.toLowerCase())) {

                    bestMatch = Math.max(bestMatch, agent.length());
                }
            }

            return bestMatch;
        }
    }

    private static class RobotsPolicy {

        private final String content;
        private final boolean allowAll;

        public RobotsPolicy(String content, boolean allowAll) {
            this.content = content;
            this.allowAll = allowAll;
        }
    }
}
