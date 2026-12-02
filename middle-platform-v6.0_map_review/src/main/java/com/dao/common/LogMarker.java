package com.dao.common;

import org.slf4j.Marker;
import org.slf4j.MarkerFactory;


public interface LogMarker {
    /*
    只记录到ERROR RECORD
     */
    Marker RECORD = MarkerFactory.getMarker("RECORD");

    /*
    只发送到即时通讯工具
     */
    Marker IM = MarkerFactory.getMarker("IM");

    /*
    只发送到Email
     */
    Marker EMAIL = MarkerFactory.getMarker("EMAIL");

    /*
    发送到Email和即时通讯工具
     */
    Marker IM_EMAIL = MarkerFactory.getMarker("IM_EMAIL");

    /*
    记录到ERROR RECORD 且发送email和即时通讯工具
     */
    Marker RECORD_IM_EMAIL = MarkerFactory.getMarker("RECORD_IM_EMAIL");

    /*
    记录到ERROR RECORD 和即时通讯工具
     */
    Marker RECORD_IM = MarkerFactory.getMarker("RECORD_IM");

    /*
    记录到ERROR RECORD 且发送email
     */
    Marker RECORD_EMAIL = MarkerFactory.getMarker("RECORD_EMAIL");
}
