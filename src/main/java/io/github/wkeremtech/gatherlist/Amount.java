package io.github.wkeremtech.gatherlist;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "64 oak planks", "oak planks 3s" or "2k glass": how many, and of what. */
public record Amount(int count, boolean stacks, String text) {
    private static final Pattern NUMBER = Pattern.compile("(\\d{1,7})(s|k|x)?");
    private static final int MOST = 999_999;

    public static Amount parse(String query) {
        String[] words = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        int count = 0;
        boolean stacks = false;
        StringBuilder rest = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            Matcher number = NUMBER.matcher(words[i]);
            // Only the first or last word is an amount, so "music disc 13" can still be found by typing "1 music disc 13".
            if (count == 0 && (i == 0 || i == words.length - 1) && number.matches()) {
                long value = Long.parseLong(number.group(1));
                if ("k".equals(number.group(2))) value *= 1000;
                stacks = "s".equals(number.group(2));
                count = (int) Math.min(MOST, value);
                continue;
            }
            if (!rest.isEmpty()) rest.append(' ');
            rest.append(words[i]);
        }
        return new Amount(count, stacks, rest.toString());
    }

    /** One when no amount was typed. */
    public int of(int stackSize) {
        if (count == 0) return 1;
        return (int) Math.min(MOST, stacks ? (long) count * stackSize : count);
    }

    /** "192 (3 stacks)" style helper: whole and broken stacks, one decimal. */
    public static String stacks(int count, int stackSize) {
        double stacks = count / (double) stackSize;
        return stacks == Math.rint(stacks) ? String.valueOf((long) stacks) : String.format(Locale.ROOT, "%.1f", stacks);
    }
}
