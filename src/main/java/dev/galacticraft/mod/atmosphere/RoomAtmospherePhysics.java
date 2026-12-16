/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.mod.atmosphere;

/**
 * Pure, unit-testable lumped-mass atmospheric solver (ADR-002).
 * <p>
 * All rooms track conserved air mass {@code n} in Air Units (1 AU = 1 block of air at 1.00 atm),
 * deriving relative pressure {@code P = n / V}. Uses 4 scalar substeps with exact analytical
 * equilibrium clamping for vacuum/sealer exchange and exact equilibrium caps for room-to-room
 * equalization so small volumes (e.g. 4-block airlocks) never oscillate or bounce at 4 Hz.
 */
public final class RoomAtmospherePhysics {
    public static final double DEFAULT_K_LEAK = 38.0;
    public static final double DEFAULT_R_COMP = 8.0;
    public static final double DEFAULT_R_FILL = 20.0;
    public static final long DEFAULT_O2_DROPLETS_PER_AU = 200L;

    public static final double HYPOXIA_PRESSURE = 0.45;
    public static final double BREATHABLE_OFF_THRESHOLD = 0.35;
    public static final double BREATHABLE_ON_THRESHOLD = 0.40;
    public static final double CONTAMINATED_FRACTION = 0.60;
    public static final double NOMINAL_SEALED_PRESSURE = 0.995;
    public static final double MAX_INTERIOR_OVERPRESSURE = 10.0;

    private static final int SUBSTEPS = 4;

    private RoomAtmospherePhysics() {
    }

    public record VacuumSealerStep(double nextAirUnits, double suppliedAu, double leakedAu, double equilibriumPressure) {
    }

    public record EqualizationStep(double nextAirA, double nextFracA, double nextAirB, double nextFracB, double transferredAu) {
    }

    public record PlanetExchangeStep(double nextAirUnits, double nextBreathableFraction, double netInfluxAu) {
    }

    /**
     * Advances a room experiencing vacuum breaches and simultaneous oxygen sealer supply
     * over {@code dt} seconds using 4 equilibrium-clamped substeps.
     */
    public static VacuumSealerStep stepVacuumAndSealers(
            double airUnits,
            int volume,
            double totalVacuumBreachArea,
            double sealerSupplyRate,
            double leakRateScale,
            double kLeak,
            double dt
    ) {
        if (volume <= 0 || dt <= 0.0) {
            return new VacuumSealerStep(Math.max(0.0, airUnits), 0.0, 0.0, 0.0);
        }
        double n = Math.max(0.0, airUnits);
        double kOut = Math.max(0.0, kLeak * totalVacuumBreachArea * leakRateScale);
        double qIn = Math.max(0.0, sealerSupplyRate);

        double nEq;
        if (kOut <= 1e-9) {
            nEq = volume;
        } else {
            double ratio = qIn / kOut;
            nEq = Math.min(volume, volume * ratio * ratio);
        }

        double h = dt / SUBSTEPS;
        double suppliedTotal = 0.0;
        double leakedTotal = 0.0;

        for (int i = 0; i < SUBSTEPS; i++) {
            double p = n / volume;
            double outStep = kOut * Math.sqrt(Math.max(0.0, p)) * h;
            double inStep = qIn * h;

            if (kOut <= 1e-9) {
                double roomCap = Math.max(0.0, volume - n);
                double actualIn = Math.min(inStep, roomCap);
                n += actualIn;
                suppliedTotal += actualIn;
                continue;
            }

            double next = n + inStep - outStep;
            // Exact monotonic equilibrium clamp prevents overshoot/bounce in tiny cabins (V = 1..16)
            if ((n >= nEq && next < nEq) || (n <= nEq && next > nEq)) {
                double deltaToEq = nEq - n;
                if (deltaToEq >= 0.0) {
                    suppliedTotal += Math.min(inStep, deltaToEq + outStep);
                    leakedTotal += outStep;
                } else {
                    suppliedTotal += inStep;
                    leakedTotal += Math.min(outStep, inStep - deltaToEq);
                }
                n = nEq;
            } else {
                if (next < 0.0) {
                    leakedTotal += n + inStep;
                    suppliedTotal += inStep;
                    n = 0.0;
                } else {
                    suppliedTotal += inStep;
                    leakedTotal += outStep;
                    n = next;
                }
            }
        }

        return new VacuumSealerStep(n, suppliedTotal, leakedTotal, nEq / volume);
    }

    /**
     * Conservatively equalizes air mass and breathable fraction between two adjacent rooms
     * across an opening of effective area {@code area}, capped at exact pressure equilibrium.
     */
    public static EqualizationStep stepRoomEqualization(
            double airA, int volA, double fracA,
            double airB, int volB, double fracB,
            double area, double kLeak, double dt
    ) {
        if (volA <= 0 || volB <= 0 || area <= 0.0 || dt <= 0.0) {
            return new EqualizationStep(airA, fracA, airB, fracB, 0.0);
        }
        double pA = airA / volA;
        double pB = airB / volB;
        double dP = pA - pB;
        if (Math.abs(dP) < 1e-6) {
            return new EqualizationStep(airA, fracA, airB, fracB, 0.0);
        }

        double rawTransfer = kLeak * area * Math.sqrt(Math.abs(dP)) * dt;
        double eqCap = Math.abs(airA * volB - airB * volA) / (double) (volA + volB);
        double transfer = Math.min(rawTransfer, eqCap);

        if (dP > 0.0) {
            transfer = Math.min(transfer, airA);
            double nextA = Math.max(0.0, airA - transfer);
            double nextB = airB + transfer;
            double nextFracB = nextB > 1e-6 ? ((airB * fracB) + (transfer * fracA)) / nextB : fracB;
            return new EqualizationStep(nextA, fracA, nextB, clamp01(nextFracB), transfer);
        } else {
            transfer = Math.min(transfer, airB);
            double nextB = Math.max(0.0, airB - transfer);
            double nextA = airA + transfer;
            double nextFracA = nextA > 1e-6 ? ((airA * fracA) + (transfer * fracB)) / nextA : fracA;
            return new EqualizationStep(nextA, clamp01(nextFracA), nextB, fracB, transfer);
        }
    }

    /**
     * Exchanges air with an external planetary atmosphere (e.g. Venus supercritical CO2 influx
     * contaminating {@code breathableFraction} or breathable Earth equalizing to 1.0 atm).
     */
    public static PlanetExchangeStep stepPlanetExchange(
            double airUnits,
            int volume,
            double breathableFraction,
            double extPressureAtm,
            double extBreathableFraction,
            double area,
            double leakRateScale,
            double kLeak,
            double dt
    ) {
        if (volume <= 0 || area <= 0.0 || dt <= 0.0) {
            return new PlanetExchangeStep(airUnits, breathableFraction, 0.0);
        }
        double targetP = Math.min(Math.max(0.0, extPressureAtm), MAX_INTERIOR_OVERPRESSURE);
        double targetN = targetP * volume;
        double currentP = airUnits / volume;
        double dP = targetP - currentP;

        if (Math.abs(dP) < 1e-5) {
            // Diffusive contamination/ventilation even near equal pressure when external air differs
            double diffRate = Math.min(1.0, 0.15 * area * dt);
            double mixedFrac = breathableFraction + (extBreathableFraction - breathableFraction) * diffRate;
            return new PlanetExchangeStep(airUnits, clamp01(mixedFrac), 0.0);
        }

        double rawFlow = kLeak * area * Math.sqrt(Math.abs(dP)) * leakRateScale * dt;
        double cap = Math.abs(targetN - airUnits);
        double flow = Math.min(rawFlow, cap);

        if (dP > 0.0) {
            // External atmosphere rushes IN (e.g. Venus 92 atm toxic gas)
            double nextN = airUnits + flow;
            double nextFrac = nextN > 1e-6
                    ? ((airUnits * breathableFraction) + (flow * extBreathableFraction)) / nextN
                    : extBreathableFraction;
            return new PlanetExchangeStep(nextN, clamp01(nextFrac), flow);
        } else {
            // Interior air leaks OUT to lower-pressure planet atmosphere
            double nextN = Math.max(0.0, airUnits - flow);
            return new PlanetExchangeStep(nextN, breathableFraction, -flow);
        }
    }

    /**
     * Evaluates hysteresis breathability bit for the chunk section BitSet.
     */
    public static boolean updateBreathableHysteresis(boolean currentlyBreathable, double pressure, double breathableFraction) {
        double effective = pressure * breathableFraction;
        if (currentlyBreathable) {
            return effective > BREATHABLE_OFF_THRESHOLD;
        }
        return effective >= BREATHABLE_ON_THRESHOLD;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
