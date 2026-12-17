package edu.whu.demo.library;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * 第三方模拟短信组件。类声明与公开方法签名保持任务书约定，不接入真实网络。
 * 记录调用与可控返回值仅使用包内可见成员，供适配器联调和测试核对。
 */
public final class LegacySmsClient {
    record PushedText(String phone, String text) {
    }

    private final List<PushedText> pushedTexts = new ArrayList<>();
    private final BooleanSupplier gateway;

    public LegacySmsClient() {
        this(() -> true);
    }

    LegacySmsClient(BooleanSupplier gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway");
    }

    public boolean pushText(String phone, String text) {
        pushedTexts.add(new PushedText(phone, text));
        return gateway.getAsBoolean();
    }

    int getPushCount() {
        return pushedTexts.size();
    }

    List<PushedText> getPushedTexts() {
        return List.copyOf(pushedTexts);
    }
}
