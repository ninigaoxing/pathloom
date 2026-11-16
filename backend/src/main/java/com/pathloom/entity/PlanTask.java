package com.pathloom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("plan_task")
public class PlanTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;
    private Long userId;
    private Integer weekIndex;
    private Long kpId;
    private String title;
    private String detail;
    private Integer estMinutes;
    private Integer sortOrder;
    private String status;
    private LocalDateTime doneAt;
}
