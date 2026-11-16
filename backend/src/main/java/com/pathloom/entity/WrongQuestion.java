package com.pathloom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wrong_question")
public class WrongQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long courseId;
    private String stem;
    private String myAnswer;
    private String correctAnswer;
    private Long kpId;
    private String cause;
    private String suggestion;
    private String practice;
    private Integer masteryDelta;
    private LocalDateTime createdAt;
}
