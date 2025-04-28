package com.apexcode.job.service;



import com.apexcode.job.domain.message.Message;
import com.apexcode.job.domain.message.MessageText;

import java.util.List;

public interface IMessageTextService {

    boolean batchInsert(List<MessageText> messageTextList);

}
