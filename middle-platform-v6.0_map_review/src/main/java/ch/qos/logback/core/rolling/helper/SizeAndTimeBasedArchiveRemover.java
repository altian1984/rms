/**
 * Logback: the reliable, generic, fast and flexible logging framework.
 * Copyright (C) 1999-2015, QOS.ch. All rights reserved.
 *
 * This program and the accompanying materials are dual-licensed under
 * either the terms of the Eclipse Public License v1.0 as published by
 * the Eclipse Foundation
 *
 *   or (per the licensee's choosing)
 *
 * under the terms of the GNU Lesser General Public License version 2.1
 * as published by the Free Software Foundation.
 */
package ch.qos.logback.core.rolling.helper;

import java.io.File;
import java.io.FilenameFilter;
import java.text.SimpleDateFormat;
import java.util.Date;

public class SizeAndTimeBasedArchiveRemover extends TimeBasedArchiveRemover {

    public SizeAndTimeBasedArchiveRemover(FileNamePattern fileNamePattern, RollingCalendar rc) {
        super(fileNamePattern, rc);
    }

    protected File[] getFilesInPeriod(Date dateOfPeriodToClean) {
        File archive0 = new File(fileNamePattern.convertMultipleArguments(dateOfPeriodToClean, 0));
        File parentDir = getParentDir(archive0);
//        String stemRegex = createStemRegex(dateOfPeriodToClean);
//        File[] matchingFileArray = FileFilterUtil.filesInFolderMatchingStemRegex(parentDir, stemRegex);
//        String fileNamePatternWithout = stemRegex.replace(".gz", "");
//        File[] matchingFileArray2 = FileFilterUtil.filesInFolderMatchingStemRegex(parentDir, fileNamePatternWithout);
//        File[] files = ArrayUtils.addAll(matchingFileArray, matchingFileArray2);
        if (parentDir == null) {
            return new File[0];
        }
        if (!parentDir.exists() || !parentDir.isDirectory()) {
            return new File[0];
        }
        if (parentDir.getName().contains("error")) {
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd");
            String sdata = sdf1.format(dateOfPeriodToClean);
            return parentDir.listFiles(new FilenameFilter() {
                public boolean accept(File dir, String name) {
                    return name.contains(sdata);
                }
            });
        }
        return parentDir.listFiles();
    }

    private String createStemRegex(final Date dateOfPeriodToClean) {
        String regex = fileNamePattern.toRegexForFixedDate(dateOfPeriodToClean);
        return FileFilterUtil.afterLastSlash(regex);
    }

}
