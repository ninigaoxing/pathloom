package com.pathloom.dto;

import com.pathloom.entity.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterReq(
            @NotBlank(message = "不能为空") @Size(min = 3, max = 20, message = "长度需在 3-20 之间") String username,
            @NotBlank(message = "不能为空") @Size(min = 6, max = 32, message = "长度需在 6-32 之间") String password,
            @Size(max = 20, message = "最长 20 个字符") String nickname) {
    }

    public record LoginReq(
            @NotBlank(message = "不能为空") String username,
            @NotBlank(message = "不能为空") String password) {
    }

    public record UserVo(Long id, String username, String nickname, String major,
                         String targetCourse, Integer weeklyHours, String preference, boolean onboarded) {
        public static UserVo of(User u) {
            return new UserVo(u.getId(), u.getUsername(), u.getNickname(), u.getMajor(),
                    u.getTargetCourse(), u.getWeeklyHours(), u.getPreference(),
                    u.getOnboarded() != null && u.getOnboarded() == 1);
        }
    }

    public record LoginResp(String token, UserVo user) {
    }

    public record ProfileReq(
            @Size(max = 20) String nickname,
            @Size(max = 80) String major,
            @Size(max = 80) String targetCourse,
            Integer weeklyHours,
            @Size(max = 20) String preference,
            Boolean onboarded) {
    }
}
