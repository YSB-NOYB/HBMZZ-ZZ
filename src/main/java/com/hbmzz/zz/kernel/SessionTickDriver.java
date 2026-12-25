/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.kernel;

import com.hbmzz.zzcore.session.GameSession;

/**
 * SessionTickDriver — 服务端 tick 到会话的推进器（接线步收尾件）。
 *
 * <p>{@link ZZCoreWiring#attach} 的契约明写"caller（Forge 入口）负责后续
 * tick 驱动"，本类就是那个 caller 的实现。职责只有一条：每来一次服务端
 * tick，按配置的间隔往会话里推 {@code tick(dt)}。
 *
 * <p>THIN ON PURPOSE：本类零数值、零状态机。间隔是配置值（缺键大声失败，
 * 不猜默认——与转接层其余各件同口径）；会话推进多少由 GameSession.tick
 * 自己定，本层不转发任何语义。SINGLE DRIVER 规则不变：一次 tick 事件
 * 只调一次 session.tick，时钟走一遍、内核 step 恰好一次。
 *
 * <p>Forge 绑定（{@code TickEvent.ServerTickEvent} 的 phase 过滤、
 * MinecraftForge.EVENT_BUS 注册）在入口层做，不在本类——本类不 import
 * 任何 Forge/Minecraft 类型，headless 可测。
 */
public final class SessionTickDriver {

    /** 每次服务端 tick 推进的会话秒数。来自配置，本类不造。 */
    private final double tickSeconds;

    private final GameSession session;

    /**
     * @param session     已接好线的会话（attach 的产物）
     * @param tickSeconds 每次服务端 tick 推进的秒数；必须为有限正数
     * @throws IllegalArgumentException 会话为空、间隔非正或 NaN/Infinity
     */
    public SessionTickDriver(GameSession session, double tickSeconds) {
        if (session == null) {
            throw new IllegalArgumentException("session must not be null");
        }
        if (!(tickSeconds > 0.0) || Double.isNaN(tickSeconds)
                || Double.isInfinite(tickSeconds)) {
            throw new IllegalArgumentException(
                    "tick seconds must be a finite positive number, got: " + tickSeconds);
        }
        this.session = session;
        this.tickSeconds = tickSeconds;
    }

    /**
     * 一次服务端 tick：向会话推一个 dt。除零防御由构造器负责，这里没有
     * 可失败的分支——坏配置在构造时就已大声拒绝。
     */
    public void onServerTick() {
        session.tick(tickSeconds);
    }

    /** 本驱动器每次 tick 推的秒数（遥测/测试用，不对外改）。 */
    public double tickSeconds() {
        return tickSeconds;
    }
}