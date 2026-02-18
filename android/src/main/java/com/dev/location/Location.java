package com.dev.location;

import com.getcapacitor.Logger;

public class Location {

    public String echo(String value) {
        Logger.info("Echo", value);
        return value;
    }
}
