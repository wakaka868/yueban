package edu.yueban.dto;

import edu.yueban.entity.WellbeingRecord;

public class WellbeingSummaryResponse {
    private int recordCount;
    private WellbeingRecord latestRecord;
    public int getRecordCount() { return recordCount; }
    public void setRecordCount(int recordCount) { this.recordCount = recordCount; }
    public WellbeingRecord getLatestRecord() { return latestRecord; }
    public void setLatestRecord(WellbeingRecord latestRecord) { this.latestRecord = latestRecord; }
}
