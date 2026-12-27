package com.example.campusclimate.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ReadingParserTest {

    @Test
    public void validPacket_isParsed() {
        StationPacket p = ReadingParser.parse(
                "{\"temp\":21.4,\"hum\":63,\"irr\":812.5,\"windSpeed\":5.2,\"windDir\":270,\"pressure\":1015.3}");
        assertNotNull(p);
        assertEquals(812.5, p.irr, 1e-9);
        assertEquals(21.4, p.temp, 1e-9);
        assertEquals(270.0, p.windDir, 1e-9);
    }

    @Test
    public void malformedJson_returnsNull() {
        assertNull(ReadingParser.parse("{\"irr\": 800,"));
        assertNull(ReadingParser.parse("not json at all"));
        assertNull(ReadingParser.parse(""));
        assertNull(ReadingParser.parse(null));
        assertNull(ReadingParser.parse("[1,2,3]"));
    }

    @Test
    public void missingOrInvalidIrradiance_returnsNull() {
        assertNull(ReadingParser.parse("{\"temp\":20}"));
        assertNull(ReadingParser.parse("{\"irr\":\"abc\"}"));
        assertNull(ReadingParser.parse("{\"irr\":-5}"));
    }

    @Test
    public void invalidOptionalField_isDroppedButPacketKept() {
        StationPacket p = ReadingParser.parse("{\"irr\":500,\"hum\":180,\"temp\":\"x\"}");
        assertNotNull(p);
        assertNull(p.hum);
        assertNull(p.temp);
    }
}