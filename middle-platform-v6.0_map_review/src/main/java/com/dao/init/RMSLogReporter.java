package com.dao.init;

import com.codahale.metrics.Timer;
import com.codahale.metrics.*;
import com.dao.common.log.RMSLogService;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Util;
import metrics_influxdb.SkipIdleReporter;
import metrics_influxdb.api.measurements.MetricMeasurementTransformer;
import metrics_influxdb.misc.Miscellaneous;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class RMSLogReporter extends SkipIdleReporter {

    private final Clock clock;

    private final Map<String,Integer> count = new HashMap<>();
    
    private RMSLogService rmsLogService;

    public static RMSLogReporter.Builder forRegistry(MetricRegistry registry) {
        return new RMSLogReporter.Builder(registry);
    }

    private RMSLogReporter(MetricRegistry registry, Clock clock, String prefix, TimeUnit rateUnit, TimeUnit durationUnit, MetricFilter filter, boolean skipIdleMetrics) {
        super(registry, "influxdb-reporter", filter, rateUnit, durationUnit, skipIdleMetrics);
        this.clock = clock;
    }

    private RMSLogReporter(MetricRegistry registry, MetricFilter filter, TimeUnit rateUnit, TimeUnit durationUnit) {
        super(registry, "influxdb-reporter", filter, rateUnit, durationUnit, true);
        this.clock = null;
    }

    public void report(SortedMap<String, Gauge> gauges, SortedMap<String, Counter> counters, SortedMap<String, Histogram> histograms, SortedMap<String, Meter> meters, SortedMap<String, Timer> timers) {
        long timestamp = this.clock.getTime();

        try {
            Iterator var8;

            Map.Entry entry;

            var8 = meters.entrySet().iterator();

            while(var8.hasNext()) {
                entry = (Map.Entry)var8.next();
                this.reportMeter((String)entry.getKey(), (Metered)entry.getValue(), timestamp);
            }

            var8 = timers.entrySet().iterator();

            while(var8.hasNext()) {
                entry = (Map.Entry)var8.next();
                this.reportTimer((String)entry.getKey(), (Timer)entry.getValue(), timestamp);
            }
        } catch (Exception var10) {
            rmsLogService.warn(null,"Unable to report to InfluxDB. Discarding data.", var10);
        }

    }

    private void reportTimer(String name, Timer timer, long timestamp) {
        if (!this.canSkipMetric(name, timer)) {
            Snapshot snapshot = timer.getSnapshot();
            int size = snapshot.size();
            Integer timeCount = count.get(name);
            if(timeCount == null){
                timeCount = 0;
            }
            if(timeCount != size){
                count.put(name,size);
                Map<String,Object> map = new HashMap<>();
                map.put("name",name);
                map.put("count",snapshot.size());
                map.put("min",this.convertDuration((double)snapshot.getMin()));
                map.put("max",this.convertDuration((double)snapshot.getMax()));
                map.put("mean",this.convertDuration(snapshot.getMean()));
                map.put("stdDev",this.convertDuration(snapshot.getStdDev()));
                map.put("50Percent",this.convertDuration(snapshot.getMedian()));
                map.put("75Percent",this.convertDuration(snapshot.get75thPercentile()));
                map.put("95Percent",this.convertDuration(snapshot.get95thPercentile()));
                map.put("99Percent",this.convertDuration(snapshot.get99thPercentile()));
                map.put("999Percent",this.convertDuration(snapshot.get999thPercentile()));
                map.put("1Minute",this.convertDuration(timer.getOneMinuteRate()));
                map.put("5Minute",this.convertDuration(timer.getFiveMinuteRate()));
                map.put("15Minute",this.convertDuration(timer.getFifteenMinuteRate()));
                map.put("meanRate",this.convertDuration(timer.getMeanRate()));
                map.put("runCount",this.convertDuration(timer.getCount()));
                Integer siteId = Util.regexSiteId(name);
                rmsLogService.trace(siteId,"性能检测:{}",Util.GSON.toJson(map));
            }

        }
    }

    private void reportMeter(String name, Metered meter, long timestamp) {
//        if (!this.canSkipMetric(name, meter)) {
//            Object[] p = this.pointsMeter[0];
//            p[0] = metricsMessage.convertTimestamp(timestamp);
//            p[1] = meter.getCount();
//            p[2] = this.convertRate(meter.getOneMinuteRate());
//            p[3] = this.convertRate(meter.getFiveMinuteRate());
//            p[4] = this.convertRate(meter.getFifteenMinuteRate());
//            p[5] = this.convertRate(meter.getMeanRate());
//
//            assert p.length == COLUMNS_METER.length;
//
//            metricsMessage.appendSeries(this.prefix, name, "", COLUMNS_METER, this.pointsMeter);
//        }
    }

    public static class Builder {
        private final MetricRegistry registry;
        private Clock clock;
        private String prefix;
        private TimeUnit rateUnit;
        private TimeUnit durationUnit;
        private MetricFilter filter;
        private boolean skipIdleMetrics;
        Map<String, String> tags;
        MetricMeasurementTransformer transformer;

        private Builder(MetricRegistry registry) {
            this.transformer = MetricMeasurementTransformer.NOOP;
            this.registry = registry;
            this.clock = Clock.defaultClock();
            this.prefix = null;
            this.rateUnit = TimeUnit.SECONDS;
            this.durationUnit = TimeUnit.MILLISECONDS;
            this.filter = MetricFilter.ALL;
            this.tags = new HashMap<>();
        }

        public RMSLogReporter.Builder withClock(Clock clock) {
            this.clock = clock;
            return this;
        }

        public RMSLogReporter.Builder prefixedWith(String prefix) {
            this.prefix = prefix;
            return this;
        }

        public RMSLogReporter.Builder convertRatesTo(TimeUnit rateUnit) {
            this.rateUnit = rateUnit;
            return this;
        }

        public RMSLogReporter.Builder convertDurationsTo(TimeUnit durationUnit) {
            this.durationUnit = durationUnit;
            return this;
        }

        public RMSLogReporter.Builder filter(MetricFilter filter) {
            this.filter = filter;
            return this;
        }

        public RMSLogReporter.Builder skipIdleMetrics(boolean skipIdleMetrics) {
            this.skipIdleMetrics = skipIdleMetrics;
            return this;
        }

        public ScheduledReporter build(RMSLogService rmsLogService) {
            RMSLogReporter rmsLogReporter = new RMSLogReporter(this.registry, this.clock, this.prefix, this.rateUnit, this.durationUnit, this.filter, this.skipIdleMetrics);
            rmsLogReporter.rmsLogService = rmsLogService;
            return rmsLogReporter;
        }

        public RMSLogReporter.Builder transformer(MetricMeasurementTransformer transformer) {
            Objects.requireNonNull(transformer, "given MetricMeasurementTransformer cannot be null");
            this.transformer = transformer;
            return this;
        }

        public RMSLogReporter.Builder tag(String tagKey, String tagValue) {
            Miscellaneous.requireNotEmptyParameter(tagKey, "tag");
            Miscellaneous.requireNotEmptyParameter(tagValue, "value");
            this.tags.put(tagKey, tagValue);
            return this;
        }
    }
}
