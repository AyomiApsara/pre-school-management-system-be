package com.preschool.management.service;

import com.preschool.management.dto.NoticeRequest;
import com.preschool.management.dto.NoticeResponse;
import com.preschool.management.entity.ClassRoom;
import com.preschool.management.entity.Notice;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.NoticePriority;
import com.preschool.management.enums.NoticeTargetType;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.ClassRoomRepository;
import com.preschool.management.repository.NoticeRepository;
import com.preschool.management.repository.TeacherRepository;
import com.preschool.management.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final ClassRoomRepository classRoomRepository;
    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;

    public NoticeService(
            NoticeRepository noticeRepository,
            ClassRoomRepository classRoomRepository,
            TeacherRepository teacherRepository,
            UserRepository userRepository
    ) {
        this.noticeRepository = noticeRepository;
        this.classRoomRepository = classRoomRepository;
        this.teacherRepository = teacherRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NoticeResponse createNotice(String username, NoticeRequest request) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);
        validateRequest(request);

        NoticeTargetType targetType = parseTargetType(request.getTargetType());
        NoticePriority priority = parsePriority(request.getPriority());

        ClassRoom classRoom = resolveClassRoomForCreate(user, request, targetType);

        Notice notice = new Notice();
        notice.setTitle(trimToNull(request.getTitle()));
        notice.setDescription(trimToNull(request.getDescription()));
        notice.setNoticeDate(request.getNoticeDate());
        notice.setExpiryDate(request.getExpiryDate());
        notice.setPriority(priority);
        notice.setTargetType(targetType);
        notice.setClassRoom(classRoom);
        notice.setCreatedBy(user);

        return mapToResponse(noticeRepository.save(notice));
    }

    public List<NoticeResponse> getNotices(String username) {
        User user = resolveUser(username);

        if (user.getRole() == Role.ADMIN) {
            return noticeRepository.findAllByActiveTrueOrderByNoticeDateDescCreatedAtDesc()
                    .stream().map(this::mapToResponse).toList();
        }

        if (user.getRole() == Role.TEACHER) {
            return noticeRepository.findAllByCreatedBy_UsernameAndActiveTrueOrderByNoticeDateDescCreatedAtDesc(username)
                    .stream().map(this::mapToResponse).toList();
        }

        throw new AccessDeniedException("Admin or teacher access required");
    }

    @Transactional
    public NoticeResponse updateNotice(String username, Long noticeId, NoticeRequest request) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);
        validateRequest(request);

        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new IllegalArgumentException("Notice not found"));

        if (user.getRole() == Role.TEACHER && !notice.getCreatedBy().getUsername().equals(username)) {
            throw new AccessDeniedException("Teachers can only edit their own notices");
        }

        NoticeTargetType targetType = parseTargetType(request.getTargetType());
        NoticePriority priority = parsePriority(request.getPriority());
        ClassRoom classRoom = resolveClassRoomForUpdate(user, request, targetType, notice);

        notice.setTitle(trimToNull(request.getTitle()));
        notice.setDescription(trimToNull(request.getDescription()));
        notice.setNoticeDate(request.getNoticeDate());
        notice.setExpiryDate(request.getExpiryDate());
        notice.setPriority(priority);
        notice.setTargetType(targetType);
        notice.setClassRoom(classRoom);

        return mapToResponse(noticeRepository.save(notice));
    }

    @Transactional
    public void deleteNotice(String username, Long noticeId) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);

        Notice notice = noticeRepository.findById(noticeId)
                .orElseThrow(() -> new IllegalArgumentException("Notice not found"));

        if (user.getRole() == Role.TEACHER && !notice.getCreatedBy().getUsername().equals(username)) {
            throw new AccessDeniedException("Teachers can only delete their own notices");
        }

        notice.setActive(false);
        notice.setUpdatedAt(java.time.LocalDateTime.now());
        noticeRepository.save(notice);
    }

    public List<NoticeResponse> getParentNotices(String username) {
        Long classRoomId = resolveParentClassRoomId(username);
        return noticeRepository.findAllByActiveTrueOrderByNoticeDateDescCreatedAtDesc().stream()
                .filter(notice -> notice.getTargetType() == NoticeTargetType.ALL
                        || (notice.getTargetType() == NoticeTargetType.CLASS
                        && notice.getClassRoom() != null
                        && notice.getClassRoom().getId().equals(classRoomId)))
                .map(this::mapToResponse)
                .toList();
    }

    public Optional<NoticeResponse> getLatestParentNotice(String username) {
        Long classRoomId = resolveParentClassRoomId(username);
        return noticeRepository.findAllByActiveTrueOrderByNoticeDateDescCreatedAtDesc().stream()
                .filter(notice -> notice.getTargetType() == NoticeTargetType.ALL
                        || (notice.getTargetType() == NoticeTargetType.CLASS
                        && notice.getClassRoom() != null
                        && notice.getClassRoom().getId().equals(classRoomId)))
                .map(this::mapToResponse)
                .findFirst();
    }

    public NoticeResponse.TeacherClassResponse getTeacherClassInfo(String username) {
        Teacher teacher = teacherRepository.findByUser_Username(username)
                .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

        if (teacher.getClassRoom() == null) {
            throw new IllegalStateException("Teacher is not assigned to a class");
        }

        NoticeResponse.TeacherClassResponse response = new NoticeResponse.TeacherClassResponse();
        response.setClassId(teacher.getClassRoom().getId());
        response.setClassName(teacher.getClassRoom().getClassName());
        response.setTeacherCode(teacher.getTeacherCode());
        return response;
    }

    private User resolveUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private void requireAdminOrTeacher(User user) {
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.TEACHER) {
            throw new AccessDeniedException("Admin or teacher access required");
        }
    }

    private Long resolveParentClassRoomId(String username) {
        User user = resolveUser(username);

        if (user.getRole() != Role.PARENT) {
            throw new AccessDeniedException("Parent access required");
        }

        Student student = user.getStudent();
        if (student == null || student.getClassRoom() == null) {
            throw new IllegalStateException("No child class found for this parent account");
        }

        return student.getClassRoom().getId();
    }

    private void validateRequest(NoticeRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (request.getNoticeDate() == null) {
            throw new IllegalArgumentException("Notice date is required");
        }
        if (request.getPriority() == null || request.getPriority().isBlank()) {
            throw new IllegalArgumentException("Priority is required");
        }
        if (request.getTargetType() == null || request.getTargetType().isBlank()) {
            throw new IllegalArgumentException("Target type is required");
        }
    }

    private NoticeTargetType parseTargetType(String value) {
        try {
            return NoticeTargetType.valueOf(value.trim().toUpperCase(Locale.ENGLISH));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid target type");
        }
    }

    private NoticePriority parsePriority(String value) {
        try {
            return NoticePriority.valueOf(value.trim().toUpperCase(Locale.ENGLISH));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid priority");
        }
    }

    private ClassRoom resolveClassRoomForCreate(User user, NoticeRequest request, NoticeTargetType targetType) {
        if (targetType == NoticeTargetType.ALL) {
            if (user.getRole() == Role.TEACHER) {
                throw new AccessDeniedException("Teachers can only create class notices");
            }

            return null;
        }

        if (request.getClassId() == null) {
            throw new IllegalArgumentException("Class is required for class-targeted notices");
        }

        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(user.getUsername())
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null || !teacher.getClassRoom().getId().equals(classRoom.getId())) {
                throw new AccessDeniedException("Teachers can only create notices for their assigned class");
            }
        }

        return classRoom;
    }

    private ClassRoom resolveClassRoomForUpdate(User user, NoticeRequest request, NoticeTargetType targetType, Notice notice) {
        if (targetType == NoticeTargetType.ALL) {
            if (user.getRole() == Role.TEACHER) {
                throw new AccessDeniedException("Teachers can only create class notices");
            }

            return null;
        }

        if (request.getClassId() == null) {
            throw new IllegalArgumentException("Class is required for class-targeted notices");
        }

        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(user.getUsername())
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null || !teacher.getClassRoom().getId().equals(classRoom.getId())) {
                throw new AccessDeniedException("Teachers can only assign their own class to notices");
            }

            if (notice.getCreatedBy() == null || !notice.getCreatedBy().getUsername().equals(user.getUsername())) {
                throw new AccessDeniedException("Teachers can only edit their own notices");
            }
        }

        return classRoom;
    }

    private NoticeResponse mapToResponse(Notice notice) {
        NoticeResponse response = new NoticeResponse();
        response.setId(notice.getId());
        response.setTitle(notice.getTitle());
        response.setDescription(notice.getDescription());
        response.setNoticeDate(notice.getNoticeDate());
        response.setExpiryDate(notice.getExpiryDate());
        response.setPriority(notice.getPriority() != null ? notice.getPriority().name() : null);
        response.setTargetType(notice.getTargetType() != null ? notice.getTargetType().name() : null);
        response.setClassId(notice.getClassRoom() != null ? notice.getClassRoom().getId() : null);
        response.setClassName(notice.getClassRoom() != null ? notice.getClassRoom().getClassName() : null);
        response.setCreatedByUserId(notice.getCreatedBy() != null ? notice.getCreatedBy().getId() : null);
        response.setCreatedByUsername(notice.getCreatedBy() != null ? notice.getCreatedBy().getUsername() : null);
        response.setActive(notice.getActive());
        response.setCreatedAt(notice.getCreatedAt());
        response.setUpdatedAt(notice.getUpdatedAt());
        return response;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}