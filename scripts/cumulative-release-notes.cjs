#!/usr/bin/env node

/*
 * Copyright (C) 2026 Darryl L. Pierce
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

"use strict";

const {execFileSync} = require("node:child_process");

const REPOSITORY_URL = "https://github.com/comixed/comixed";

const CATEGORIES = [
    "Breaking Changes",
    "Features",
    "Bug Fixes",
    "Performance Improvements",
    "Improvements",
    "Removals",
    "Documentation",
    "Other Changes",
];

function git(args, cwd) {
    return execFileSync("git", args, {
        cwd,
        encoding: "utf8",
        maxBuffer: 32 * 1024 * 1024,
    }).trim();
}

function parseVersion(version) {
    const match = version.match(/^v?(\d+)\.(\d+)\.(\d+)/);

    if (!match) {
        throw new Error(
            `Cannot determine release line from version: ${version}`,
        );
    }

    return {
        major: Number(match[1]),
        minor: Number(match[2]),
        patch: Number(match[3]),
    };
}

function compareReleaseLines(left, right) {
    return left.major - right.major || left.minor - right.minor;
}

function compareVersions(left, right) {
    return compareReleaseLines(left, right) || left.patch - right.patch;
}

function findPreviousStableTag(version, cwd) {
    const target = parseVersion(version);

    const tags = git(["tag", "--list", "v[0-9]*"], cwd)
        .split("\n")
        .filter(Boolean)
        .map((tag) => {
            const match = tag.match(/^v(\d+)\.(\d+)\.(\d+)$/);

            if (!match) {
                return null;
            }

            return {
                tag,
                version: {
                    major: Number(match[1]),
                    minor: Number(match[2]),
                    patch: Number(match[3]),
                },
            };
        })
        .filter(Boolean)
        .filter(
            ({version: candidate}) =>
                compareReleaseLines(candidate, target) < 0,
        )
        .sort((left, right) =>
            compareVersions(left.version, right.version),
        );

    return tags.length > 0 ? tags[tags.length - 1].tag : null;
}

function normalizeLegacySubject(subject) {
    let normalized = subject.trim();

    if (/^\[VERSION\]/i.test(normalized)) {
        return null;
    }

    // Remove historical metadata prefixes while retaining the actual subject.
    let previous;

    do {
        previous = normalized;

        normalized = normalized
            .replace(/^\[FIX\]\s*/i, "")
            .replace(/^\[ISSUE\s+#?\d+\]\s*/i, "");
    } while (normalized !== previous);

    return normalized;
}

function isIgnoredCommit(subject) {
    return (
        // Legacy dependency-update commits.
        /^Bump .+ from .+ to .+(?: in .+)?$/i.test(subject) ||
        /^Updated dependency .+$/i.test(subject) ||

        // Legacy and explicit version-management commits.
        /^(?:Bump|Update|Updated|Set|Changed|Change)\s+(?:the\s+)?(?:development\s+)?version(?:\s|$)/i.test(
            subject,
        ) ||
        /^(?:Release|Prepare)\s+version(?:\s|$)/i.test(subject) ||
        /^Version\s+(?:bump|update|changed|updated)(?:\s|$)/i.test(subject)
    );
}

function classifyCommit(subject, body) {
    const normalizedSubject = normalizeLegacySubject(subject);

    if (!normalizedSubject || isIgnoredCommit(normalizedSubject)) {
        return null;
    }

    const conventional = normalizedSubject.match(
        /^([a-zA-Z0-9-]+)(?:\(([^)]+)\))?(!)?:\s*(.+)$/,
    );

    if (conventional) {
        const [, type, scope, breakingMarker, description] = conventional;

        const breakingFooter = body.match(
            /^BREAKING[ -]CHANGE:\s*(.+(?:\n(?![A-Za-z-]+:).+)*)/im,
        );

        if (breakingMarker || breakingFooter) {
            return {
                category: "Breaking Changes",
                description,
                scope,
                breakingDetails: breakingFooter?.[1]?.trim(),
            };
        }

        const categories = {
            feat: "Features",
            fix: "Bug Fixes",
            perf: "Performance Improvements",
            refactor: "Improvements",
            style: "Improvements",
            docs: "Documentation",
            build: "Other Changes",
            ci: "Other Changes",
            revert: "Other Changes",
        };

        if (type === "chore" || type === "test") {
            return null;
        }

        return {
            category: categories[type] || "Other Changes",
            description,
            scope,
        };
    }

    // Security-related legacy commits are bug fixes.
    if (/^Security\s+(?:fix|patch|upgrade|update)\b/i.test(normalizedSubject)) {
        return {
            category: "Bug Fixes",
            description: normalizedSubject,
        };
    }

    // Older commits predate the Conventional Commit format.
    const legacy = normalizedSubject.match(
        /^(Added|Add|Created|Create|Fixed|Fix|Changed|Change|Improved|Improve|Updated|Update|Refactored|Refactor|Repackaged|Repackage|Upgraded|Upgrade|Removed|Remove|Deleted|Delete)\s+(.+)$/i,
    );

    if (legacy) {
        const verb = legacy[1].toLowerCase();

        const categories = {
            added: "Features",
            add: "Features",
            created: "Features",
            create: "Features",
            fixed: "Bug Fixes",
            fix: "Bug Fixes",
            changed: "Improvements",
            change: "Improvements",
            improved: "Improvements",
            improve: "Improvements",
            updated: "Improvements",
            update: "Improvements",
            refactored: "Improvements",
            refactor: "Improvements",
            repackaged: "Improvements",
            repackage: "Improvements",
            upgraded: "Improvements",
            upgrade: "Improvements",
            removed: "Removals",
            remove: "Removals",
            deleted: "Removals",
            delete: "Removals",
        };

        return {
            category: categories[verb],
            description: normalizedSubject,
        };
    }

    // Keep substantive legacy commits rather than silently discarding them.
    return {
        category: "Other Changes",
        description: normalizedSubject,
    };
}

function readCommits(base, target, cwd) {
    const output = git(
        [
            "log",
            "--reverse",
            "--no-merges",
            "--format=%H%x00%s%x00%b%x00%x1e",
            `${base}..${target}`,
        ],
        cwd,
    );

    return output
        .split("\x1e")
        .map((record) => record.replace(/^\s+|\s+$/g, ""))
        .filter(Boolean)
        .map((record) => {
            const fields = record.split("\x00");
            const hash = fields.shift();
            const subject = fields.shift();
            const body = fields.join("\x00").replace(/\x00+$/, "").trim();

            return {
                hash,
                subject,
                body,
            };
        });
}

function formatEntry(commit, classification) {
    const scope = classification.scope
        ? `**${classification.scope}:** `
        : "";

    const breakingDetails = classification.breakingDetails
        ? ` — ${classification.breakingDetails}`
        : "";

    const shortHash = commit.hash.slice(0, 9);
    const commitUrl = `${REPOSITORY_URL}/commit/${commit.hash}`;

    return (
        `- ${scope}${classification.description}${breakingDetails} ` +
        `([${shortHash}](${commitUrl}))`
    );
}

function generateNotes(version, target, cwd = process.cwd()) {
    const previousStableTag = findPreviousStableTag(version, cwd);

    let base;

    if (previousStableTag) {
        base = git(["merge-base", previousStableTag, target], cwd);
    } else {
        // First release line: include the repository's available history.
        base = git(["rev-list", "--max-parents=0", target], cwd)
            .split("\n")[0];
    }

    const commits = readCommits(base, target, cwd);
    const grouped = new Map(CATEGORIES.map((category) => [category, []]));

    for (const commit of commits) {
        const classification = classifyCommit(commit.subject, commit.body);

        if (classification) {
            grouped.get(classification.category).push(
                formatEntry(commit, classification),
            );
        }
    }

    const sections = CATEGORIES
        .filter((category) => grouped.get(category).length > 0)
        .map(
            (category) =>
                `## ${category}\n\n${grouped.get(category).join("\n")}`,
        );

    if (sections.length === 0) {
        return "No user-facing changes in this release line.";
    }

    return sections.join("\n\n");
}

async function generateNotesPlugin(_pluginConfig, context) {
    return generateNotes(
        context.nextRelease.version,
        "HEAD",
        context.cwd,
    );
}

module.exports = {
    generateNotes: generateNotesPlugin,
};

// Allow local testing without running semantic-release.
if (require.main === module) {
    const [version, target = "HEAD"] = process.argv.slice(2);

    if (!version) {
        console.error(
            "Usage: node scripts/cumulative-release-notes.cjs <version> [git-ref]",
        );
        process.exit(1);
    }

    try {
        const notes = generateNotes(version, target);
        process.stdout.write(`${notes}\n`);
    } catch (error) {
        console.error(error.message);
        process.exit(1);
    }
}
