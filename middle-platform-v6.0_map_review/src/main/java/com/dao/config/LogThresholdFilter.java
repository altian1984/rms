package com.dao.config;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;

public class LogThresholdFilter extends Filter<ILoggingEvent> {

    Level level;

    public LogThresholdFilter(){

    }

    @Override
    public FilterReply decide(ILoggingEvent iLoggingEvent) {
        if (!this.isStarted()) {
            return FilterReply.NEUTRAL;
        } else {
            if(iLoggingEvent.getLevel().levelInt == Level.INFO_INT && !iLoggingEvent.getMessage().contains("Application")){
                //非application的info日志在控制台忽略
                return FilterReply.DENY;
            }else{
                return iLoggingEvent.getLevel().isGreaterOrEqual(this.level) ? FilterReply.NEUTRAL : FilterReply.DENY;
            }
        }
    }

    public void setLevel(String level) {
        this.level = Level.toLevel(level);
    }

    public void start() {
        if (this.level != null) {
            super.start();
        }

    }
}
