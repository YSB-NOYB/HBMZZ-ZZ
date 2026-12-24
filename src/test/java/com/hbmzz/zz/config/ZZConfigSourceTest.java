/*
 * HBMZZ-ZZ — GPL-3.0, see LICENSE.
 */

package com.hbmzz.zz.config;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 配置源测试：ZZConfigSource 是 zz-core ConfigSource 的转接层镜像，
 * 解析语义与守卫（重复键、UTF-8、无默认）对齐 zz-core ConfigSourceTest。
 */
public class ZZConfigSourceTest {

    @Test
    public void parsesKeyValueLines() {
        ZZConfigSource c = ZZConfigSource.parse(
                "zz.event.sinks = panel-a, panel-b\n"
                        + "# comment line\n"
                        + "\n"
                        + "zz.command.targets = session\n");

        assertEquals(Arrays.asList("panel-a", "panel-b"),
                c.values("zz.event.sinks"));
        assertEquals(Arrays.asList("session"), c.values("zz.command.targets"));
        assertEquals(2, c.keys().size());
    }

    @Test
    public void roundTripsToCanonicalText() {
        String text = "zz.event.sinks = a, b\nzz.command.targets = c\n";
        assertEquals(text, ZZConfigSource.parse(text).toText());
    }

    @Test
    public void missingKeyYieldsEmptyList() {
        ZZConfigSource c = ZZConfigSource.parse("zz.event.sinks = a");
        assertTrue(c.values("nope").isEmpty());
        assertFalse(c.has("nope"));
    }

    @Test(expected = IllegalStateException.class)
    public void requireFailsLoudlyOnMissingKey() {
        ZZConfigSource.parse("zz.event.sinks = a").require("zz.command.targets");
    }

    @Test(expected = IllegalStateException.class)
    public void requireFailsLoudlyOnEmptyValueList() {
        ZZConfigSource.parse("zz.event.sinks =").require("zz.event.sinks");
    }

    @Test(expected = IllegalArgumentException.class)
    public void duplicateKeyRejected() {
        ZZConfigSource.parse("zz.event.sinks = a\nzz.event.sinks = b");
    }

    @Test(expected = IllegalArgumentException.class)
    public void lineWithoutSeparatorRejected() {
        ZZConfigSource.parse("zz.event.sinks = a\nbroken line");
    }

    @Test
    public void parsesAsUtf8FromBytes() throws UnsupportedEncodingException {
        byte[] bytes = "zz.event.sinks = 方块面板\n"
                .getBytes("UTF-8");
        ZZConfigSource c = ZZConfigSource.parseBytes(bytes);
        assertEquals(Arrays.asList("方块面板"), c.values("zz.event.sinks"));
    }

    @Test
    public void parsesStreamAndClosesIt() throws Exception {
        ZZConfigSource c = ZZConfigSource.parseStream(
                new ByteArrayInputStream("zz.command.targets = t\n".getBytes("UTF-8")));
        assertEquals(Arrays.asList("t"), c.values("zz.command.targets"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullTextRejected() {
        ZZConfigSource.parse(null);
    }
}