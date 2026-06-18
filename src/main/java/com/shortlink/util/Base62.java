package com.shortlink.util;

/**
 * Base62 编解码工具。
 *
 * <h3>为什么选 Base62：</h3>
 * <ol>
 *   <li>字符集 = [0-9a-zA-Z]，62 个字符，URL 安全，无需转义</li>
 *   <li>对比 Base64：无 +/= 等 URL 不安全字符，短链接可直接复制粘贴</li>
 *   <li>对比纯数字：短得多 — 7 位 Base62 ≈ 3.5 万亿 ID 空间，足够用</li>
 * </ol>
 *
 * <h3>与雪花 ID 的配合：</h3>
 * 雪花 ID → long → Base62 编码 → 短码（如 "3dK2m9x"）
 * <p>解码时逆过程：短码 → long → 雪花 ID → 查数据库
 */
public final class Base62 {

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final char[] CHARS = ALPHABET.toCharArray();
    private static final int BASE = 62;

    private Base62() {
    }

    /**
     * 将 long 编码为 Base62 字符串。
     *
     * @param num 大于等于 0 的整数
     * @return Base62 编码字符串
     */
    public static String encode(long num) {
        if (num == 0) {
            return "0";
        }
        StringBuilder sb = new StringBuilder();
        long n = num;
        while (n > 0) {
            sb.append(CHARS[(int) (n % BASE)]);
            n /= BASE;
        }
        return sb.reverse().toString();
    }

    /**
     * 将 Base62 字符串解码为 long。
     *
     * @param str Base62 编码字符串
     * @return 原始数值
     * @throws IllegalArgumentException 如果包含非法字符
     */
    public static long decode(String str) {
        long result = 0;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            int value = indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("非法 Base62 字符: " + c);
            }
            result = result * BASE + value;
        }
        return result;
    }

    private static int indexOf(char c) {
        for (int i = 0; i < CHARS.length; i++) {
            if (CHARS[i] == c) {
                return i;
            }
        }
        return -1;
    }
}
