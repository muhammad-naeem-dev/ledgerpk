package com.ledgerpk.ledger;

import java.util.List;
import java.util.UUID;

/**
 * A request to move money. It has two or more lines, and its debits always equal its credits.
 * An unbalanced posting cannot even be created.
 */
public record Posting(String description, List<Line> lines) {

    public record Line(UUID accountId, Direction direction, long amount) {
    }

    public Posting {
        lines = List.copyOf(lines);
        if (lines.size() < 2) {
            throw new IllegalArgumentException("A posting needs at least two lines");
        }
        long debits = 0;
        long credits = 0;
        for (Line line : lines) {
            if (line.amount() <= 0) {
                throw new IllegalArgumentException("Every line amount must be greater than 0");
            }
            if (line.direction() == Direction.DEBIT) {
                debits = Math.addExact(debits, line.amount());
            } else {
                credits = Math.addExact(credits, line.amount());
            }
        }
        if (debits != credits) {
            throw new IllegalArgumentException("Debits " + debits + " must equal credits " + credits);
        }
    }

    /** Money moves from one account to another: debit the sender, credit the receiver. */
    public static Posting transfer(UUID from, UUID to, long amount, String description) {
        return new Posting(description, List.of(
                new Line(from, Direction.DEBIT, amount),
                new Line(to, Direction.CREDIT, amount)));
    }
}