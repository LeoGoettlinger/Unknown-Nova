package net.spectre.client.module.impl.movement;

public final class AirJumpBudgetChecks {
    static void run() {
        AirJumpBudget budget = new AirJumpBudget();
        check(!budget.consume(true), "enabling in mid-air must not grant a jump");
        budget.observeGround(true);
        budget.observeGround(false);
        check(budget.consume(true), "landing grants one air jump");
        check(!budget.consume(true), "a second input cannot grant a third jump");
        for (int tick = 0; tick < 100; tick++) budget.observeGround(false);
        check(!budget.consume(true), "airborne ticks do not replenish the jump");
        budget.observeGround(true);
        check(budget.consume(true), "another landing replenishes the jump");
        budget.observeGround(true);
        budget.reset();
        check(!budget.consume(true), "disable, respawn or world change clears the budget");
        check(budget.consume(false), "Free mode works without a landing");
        check(budget.consume(false), "Free mode permits repeated jumps");
        budget.observeGround(true);
        check(budget.consume(false), "a Free-mode jump spends the same budget");
        check(!budget.consume(true), "switching modes in mid-air does not grant an extra jump");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
