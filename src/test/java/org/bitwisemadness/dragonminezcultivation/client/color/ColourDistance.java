package org.bitwisemadness.dragonminezcultivation.client.color;

/**
 * The colour-separation metric canon A83.1 asks for: CIE L*a*b* (D65
 * white point, sRGB primaries) and the CIEDE2000 distance
 * {@code dE00}. Test scope only - production code stays pure integer
 * arithmetic - so the unit suite can state, honestly, exactly how far
 * a grade swatch sits from a realm colour.
 *
 * <p>Why dE00: A83.1 wants "visible against ... while harmonizing",
 * which is a perceptual judgement. CIE76 ({@code dE*ab}) is the
 * trivial-to-compute alternative but is famously non-uniform - it
 * overstates separation in the blue region and understates it in
 * greens, which is exactly where two of the three paths' grade
 * families live. dE00 is the standard correction for that, needs no
 * tuning parameters, and its published guides put "different at a
 * glance" at roughly 2-10 and "clearly a different colour" above 10,
 * so the suite's threshold of 20 is a deliberately conservative
 * "reads at a glance on a 32px item texture" bar.</p>
 */
final class ColourDistance {

    /** 25^7, the CIEDE2000 chroma denominator constant. */
    private static final double POW_25_7 = 6103515625.0;

    private ColourDistance() {
    }

    /**
     * @param rgb1 the first packed RGB colour
     * @param rgb2 the second packed RGB colour
     * @return the CIEDE2000 distance between them (0 = identical)
     */
    static double deltaE2000(int rgb1, int rgb2) {
        double[] lab1 = lab(rgb1);
        double[] lab2 = lab(rgb2);
        double l1 = lab1[0];
        double a1 = lab1[1];
        double b1 = lab1[2];
        double l2 = lab2[0];
        double a2 = lab2[1];
        double b2 = lab2[2];

        double c1 = Math.hypot(a1, b1);
        double c2 = Math.hypot(a2, b2);
        double cBar = (c1 + c2) / 2.0D;
        double g = 0.5D * (1.0D - Math.sqrt(Math.pow(cBar, 7)
                / (Math.pow(cBar, 7) + POW_25_7)));
        double a1Prime = (1.0D + g) * a1;
        double a2Prime = (1.0D + g) * a2;
        double c1Prime = Math.hypot(a1Prime, b1);
        double c2Prime = Math.hypot(a2Prime, b2);
        double h1Prime = c1Prime == 0.0D ? 0.0D : hueDegrees(a1Prime, b1);
        double h2Prime = c2Prime == 0.0D ? 0.0D : hueDegrees(a2Prime, b2);

        double deltaLPrime = l2 - l1;
        double deltaCPrime = c2Prime - c1Prime;
        double deltaHuePrime = 0.0D;
        if (c1Prime * c2Prime != 0.0D) {
            deltaHuePrime = h2Prime - h1Prime;
            if (deltaHuePrime > 180.0D) {
                deltaHuePrime -= 360.0D;
            } else if (deltaHuePrime < -180.0D) {
                deltaHuePrime += 360.0D;
            }
        }
        double deltaHPrime = 2.0D * Math.sqrt(c1Prime * c2Prime)
                * Math.sin(Math.toRadians(deltaHuePrime) / 2.0D);

        double lBarPrime = (l1 + l2) / 2.0D;
        double cBarPrime = (c1Prime + c2Prime) / 2.0D;
        double hBarPrime = h1Prime + h2Prime;
        if (Math.abs(h1Prime - h2Prime) > 180.0D) {
            hBarPrime = h1Prime + h2Prime < 360.0D
                    ? h1Prime + h2Prime + 360.0D
                    : h1Prime + h2Prime - 360.0D;
        }
        hBarPrime /= 2.0D;

        double t = 1.0D - 0.17D * Math.cos(Math.toRadians(hBarPrime - 30.0D))
                + 0.24D * Math.cos(Math.toRadians(2.0D * hBarPrime))
                + 0.32D * Math.cos(Math.toRadians(3.0D * hBarPrime + 6.0D))
                - 0.20D * Math.cos(Math.toRadians(4.0D * hBarPrime - 63.0D));
        double deltaTheta = 30.0D * Math.exp(
                -Math.pow((hBarPrime - 275.0D) / 25.0D, 2));
        double rC = 2.0D * Math.sqrt(Math.pow(cBarPrime, 7)
                / (Math.pow(cBarPrime, 7) + POW_25_7));
        double sL = 1.0D + (0.015D * Math.pow(lBarPrime - 50.0D, 2))
                / Math.sqrt(20.0D + Math.pow(lBarPrime - 50.0D, 2));
        double sC = 1.0D + 0.045D * cBarPrime;
        double sH = 1.0D + 0.015D * cBarPrime * t;
        double rT = -Math.sin(Math.toRadians(2.0D * deltaTheta)) * rC;

        return Math.sqrt(Math.pow(deltaLPrime / sL, 2)
                + Math.pow(deltaCPrime / sC, 2)
                + Math.pow(deltaHPrime / sH, 2)
                + rT * (deltaCPrime / sC) * (deltaHPrime / sH));
    }

    /**
     * @param rgb a packed RGB colour
     * @return its CIE L*a*b* chroma C* (0 = neutral grey)
     */
    static double chroma(int rgb) {
        double[] lab = lab(rgb);
        return Math.hypot(lab[1], lab[2]);
    }

    /**
     * @param rgb a packed RGB colour
     * @return its CIE L*a*b* hue angle in degrees (0-360)
     */
    static double hueDegrees(int rgb) {
        double[] lab = lab(rgb);
        return hueDegrees(lab[1], lab[2]);
    }

    /**
     * @param rgb a packed RGB colour
     * @return its CIE L* lightness (0-100)
     */
    static double lightness(int rgb) {
        return lab(rgb)[0];
    }

    /** sRGB (gamma-expanded) to CIE L*a*b* with the D65 white point. */
    private static double[] lab(int rgb) {
        double r = gamma((rgb >> 16 & 0xFF) / 255.0D);
        double g = gamma((rgb >> 8 & 0xFF) / 255.0D);
        double b = gamma((rgb & 0xFF) / 255.0D);

        double x = r * 0.4124D + g * 0.3576D + b * 0.1805D;
        double y = r * 0.2126D + g * 0.7152D + b * 0.0722D;
        double z = r * 0.0193D + g * 0.1192D + b * 0.9505D;

        double fx = labCurve(x / 0.95047D);
        double fy = labCurve(y);
        double fz = labCurve(z / 1.08883D);
        return new double[] {
            116.0D * fy - 16.0D,
            500.0D * (fx - fy),
            200.0D * (fy - fz)
        };
    }

    private static double hueDegrees(double a, double b) {
        double hue = Math.toDegrees(Math.atan2(b, a));
        if (hue < 0.0D) {
            hue += 360.0D;
        }
        return hue;
    }

    private static double gamma(double channel) {
        return channel <= 0.04045D
                ? channel / 12.92D
                : Math.pow((channel + 0.055D) / 1.055D, 2.4D);
    }

    private static double labCurve(double ratio) {
        return ratio > 0.008856D
                ? Math.cbrt(ratio)
                : 7.787D * ratio + 16.0D / 116.0D;
    }
}
