package com.apexcode.judge.sandbox.model;

import java.util.ArrayList;
import java.util.List;

/** 将题目定义的参数文本解析为稳定的 argv，支持引号和反斜杠。 */
public final class CommandLineArguments {

    private CommandLineArguments() {
    }

    public static String[] parse(String input) {
        if (input == null || input.isBlank()) {
            return new String[0];
        }
        List<String> arguments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean escaped = false;
        boolean started = false;
        for (char character : input.toCharArray()) {
            if (escaped) {
                current.append(character);
                escaped = false;
            } else if (character == '\\') {
                started = true;
                escaped = true;
            } else if (quote != 0 && character == quote) {
                quote = 0;
            } else if (quote == 0 && (character == '\'' || character == '"')) {
                started = true;
                quote = character;
            } else if (quote == 0 && Character.isWhitespace(character)) {
                if (started) {
                    arguments.add(current.toString());
                    current.setLength(0);
                    started = false;
                }
            } else {
                started = true;
                current.append(character);
            }
        }
        if (escaped) {
            current.append('\\');
        }
        if (quote != 0) {
            throw new IllegalArgumentException("判题参数包含未闭合引号");
        }
        if (started) {
            arguments.add(current.toString());
        }
        return arguments.toArray(String[]::new);
    }
}
