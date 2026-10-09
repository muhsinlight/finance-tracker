package com.takuma.finance_tracker.service;

import com.takuma.finance_tracker.dto.ReceiptReadResponse;

public interface ReceiptService {

	ReceiptReadResponse read(byte[] image);

}
