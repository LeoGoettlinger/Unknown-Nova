package net.spectre.client.module.impl.movement;

public final class AntiVoidRangeChecks {
   public static void main(String[] args) {
      AirJumpBudgetChecks.run();
      MovementTimerPolicyChecks.run();
      net.spectre.client.module.impl.misc.AntiAfkCycleChecks.run();
      check(AntiVoidRange.contains(-64, -64), "world minimum included");
      check(AntiVoidRange.contains(-79, -64), "lower boundary included");
      check(!AntiVoidRange.contains(-63.99, -64), "above world minimum excluded");
      check(!AntiVoidRange.contains(-79.01, -64), "below window excluded");
      check(AntiVoidRange.contains(0, 0), "dimensions with a different minimum");
      check(!AntiVoidRange.contains(Double.NaN, 0), "NaN excluded");
      check(!AntiVoidRange.contains(Double.NEGATIVE_INFINITY, 0), "infinity excluded");
   }

   private static void check(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
