package cn.cikian.logPlus.utils;


/**
 * @author Cikian
 * @version 1.0
 * @implNote
 * @see <a href="https://www.cikian.cn">https://www.cikian.cn</a>
 * @since 2025-10-10 13:41
 */
public class CP {
    // ANSI颜色代码
    public static final String RESET = "\u001B[0m";
    public static final String BLACK = "\u001B[30m";
    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String PURPLE = "\u001B[35m";
    public static final String CYAN = "\u001B[36m";
    public static final String WHITE = "\u001B[37m";

    public static void printInfo(String content) {
        System.out.println(WHITE + content + RESET);
    }

    public static void printError(String content) {
        System.out.println(RED + content + RESET);
    }

    public static void printOk(String content) {
        System.out.println(GREEN + content + RESET);
    }

    public static void printWarning(String content) {
        System.out.println(YELLOW + content + RESET);
    }

    public static void printInfo(String prefix, String content) {
        System.out.print(BLUE + prefix + RESET);
        System.out.println(WHITE + content + RESET);
    }

    public static void printError(String prefix, String content) {
        System.out.print(BLUE + prefix + RESET);
        System.out.println(RED + content + RESET);
    }

    public static void printOk(String prefix, String content) {
        System.out.print(BLUE + prefix + RESET);
        System.out.println(GREEN + content + RESET);
    }

    public static void printWarning(String prefix, String content) {
        System.out.print(BLUE + prefix + RESET);
        System.out.println(YELLOW + content + RESET);
    }



}
