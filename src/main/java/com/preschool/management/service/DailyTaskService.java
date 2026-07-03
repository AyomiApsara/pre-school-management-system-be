package com.preschool.management.service;

import com.preschool.management.dto.DailyTaskRequest;
import com.preschool.management.dto.DailyTaskResponse;
import com.preschool.management.entity.ClassRoom;
import com.preschool.management.entity.DailyTask;
import com.preschool.management.entity.Student;
import com.preschool.management.entity.Teacher;
import com.preschool.management.entity.User;
import com.preschool.management.enums.Role;
import com.preschool.management.repository.ClassRoomRepository;
import com.preschool.management.repository.DailyTaskRepository;
import com.preschool.management.repository.StudentRepository;
import com.preschool.management.repository.TeacherRepository;
import com.preschool.management.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DailyTaskService {

    private final DailyTaskRepository dailyTaskRepository;
    private final ClassRoomRepository classRoomRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;

    public DailyTaskService(
            DailyTaskRepository dailyTaskRepository,
            ClassRoomRepository classRoomRepository,
            TeacherRepository teacherRepository,
            StudentRepository studentRepository,
            UserRepository userRepository
    ) {
        this.dailyTaskRepository = dailyTaskRepository;
        this.classRoomRepository = classRoomRepository;
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public DailyTaskResponse createDailyTask(String username, DailyTaskRequest request) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);
        validateCreateRequest(request);

        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(username)
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null || !teacher.getClassRoom().getId().equals(classRoom.getId())) {
                throw new AccessDeniedException("Teachers can only create tasks for their assigned class");
            }
        }

        DailyTask dailyTask = new DailyTask();
        dailyTask.setTitle(trimToNull(request.getTitle()));
        dailyTask.setDescription(trimToNull(request.getDescription()));
        dailyTask.setHomework(trimToNull(request.getHomework()));
        dailyTask.setRequiredItemsForNextDay(trimToNull(request.getRequiredItemsForNextDay()));
        dailyTask.setTeacherInstructions(trimToNull(request.getTeacherInstructions()));
        dailyTask.setTaskDate(request.getTaskDate());
        dailyTask.setClassRoom(classRoom);
        dailyTask.setCreatedByUser(user);

        return mapToResponse(dailyTaskRepository.save(dailyTask));
    }

    public List<DailyTaskResponse> getDailyTasksForCurrentUser(String username) {
        User user = resolveUser(username);

        if (user.getRole() == Role.ADMIN) {
            return dailyTaskRepository.findAllByActiveTrueOrderByTaskDateDescCreatedAtDesc()
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(username)
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null) {
                return List.of();
            }

                return dailyTaskRepository.findAllByClassRoom_IdAndActiveTrueOrderByTaskDateDescCreatedAtDesc(teacher.getClassRoom().getId())
                    .stream()
                    .map(this::mapToResponse)
                    .toList();
        }

        throw new AccessDeniedException("Daily tasks access requires admin or teacher role");
    }

    public List<DailyTaskResponse> getParentDailyTasks(String username) {
        Long classRoomId = resolveParentClassRoomId(username);
        return dailyTaskRepository.findAllByClassRoom_IdAndActiveTrueOrderByTaskDateDescCreatedAtDesc(classRoomId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public Optional<DailyTaskResponse> getLatestParentDailyTask(String username) {
        Long classRoomId = resolveParentClassRoomId(username);
        return dailyTaskRepository.findTopByClassRoom_IdAndActiveTrueOrderByTaskDateDescCreatedAtDesc(classRoomId)
                .map(this::mapToResponse);
    }

    @Transactional
    public DailyTaskResponse updateDailyTask(String username, Long taskId, DailyTaskRequest request) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);
        validateCreateRequest(request);

        DailyTask dailyTask = dailyTaskRepository.findByIdAndActiveTrue(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Daily task not found"));

        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new IllegalArgumentException("Class room not found"));

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(username)
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null || !teacher.getClassRoom().getId().equals(classRoom.getId())) {
                throw new AccessDeniedException("Teachers can only update tasks for their assigned class");
            }

            if (!teacher.getClassRoom().getId().equals(dailyTask.getClassRoom().getId())) {
                throw new AccessDeniedException("Teachers can only update tasks in their assigned class");
            }
        }

        dailyTask.setTitle(trimToNull(request.getTitle()));
        dailyTask.setDescription(trimToNull(request.getDescription()));
        dailyTask.setHomework(trimToNull(request.getHomework()));
        dailyTask.setRequiredItemsForNextDay(trimToNull(request.getRequiredItemsForNextDay()));
        dailyTask.setTeacherInstructions(trimToNull(request.getTeacherInstructions()));
        dailyTask.setTaskDate(request.getTaskDate());
        dailyTask.setClassRoom(classRoom);
        dailyTask.setUpdatedAt(LocalDateTime.now());

        return mapToResponse(dailyTaskRepository.save(dailyTask));
    }

    @Transactional
    public void deleteDailyTask(String username, Long taskId) {
        User user = resolveUser(username);
        requireAdminOrTeacher(user);

        DailyTask dailyTask = dailyTaskRepository.findByIdAndActiveTrue(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Daily task not found"));

        if (user.getRole() == Role.TEACHER) {
            Teacher teacher = teacherRepository.findByUser_Username(username)
                    .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

            if (teacher.getClassRoom() == null || !teacher.getClassRoom().getId().equals(dailyTask.getClassRoom().getId())) {
                throw new AccessDeniedException("Teachers can only delete tasks from their assigned class");
            }
        }

        dailyTask.setActive(false);
        dailyTask.setUpdatedAt(LocalDateTime.now());
        dailyTaskRepository.save(dailyTask);
    }

    public DailyTaskResponse.TeacherClassResponse getTeacherClassInfo(String username) {
        Teacher teacher = teacherRepository.findByUser_Username(username)
                .orElseThrow(() -> new IllegalArgumentException("Teacher profile not found"));

        if (teacher.getClassRoom() == null) {
            throw new IllegalStateException("Teacher is not assigned to a class");
        }

        DailyTaskResponse.TeacherClassResponse response = new DailyTaskResponse.TeacherClassResponse();
        response.setClassId(teacher.getClassRoom().getId());
        response.setClassName(teacher.getClassRoom().getClassName());
        response.setTeacherCode(teacher.getTeacherCode());
        return response;
    }

    private User resolveUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() == null) {
            throw new IllegalArgumentException("User role not found");
        }

        return user;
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

    private void validateCreateRequest(DailyTaskRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (request.getTaskDate() == null) {
            throw new IllegalArgumentException("Task date is required");
        }
        if (request.getClassId() == null) {
            throw new IllegalArgumentException("Class is required");
        }
    }

    private void requireAdminOrTeacher(User user) {
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.TEACHER) {
            throw new AccessDeniedException("Admin or teacher access required");
        }
    }

    private DailyTaskResponse mapToResponse(DailyTask dailyTask) {
        DailyTaskResponse response = new DailyTaskResponse();
        response.setId(dailyTask.getId());
        response.setTitle(dailyTask.getTitle());
        response.setDescription(dailyTask.getDescription());
        response.setHomework(dailyTask.getHomework());
        response.setRequiredItemsForNextDay(dailyTask.getRequiredItemsForNextDay());
        response.setTeacherInstructions(dailyTask.getTeacherInstructions());
        response.setTaskDate(dailyTask.getTaskDate());
        response.setClassId(dailyTask.getClassRoom() != null ? dailyTask.getClassRoom().getId() : null);
        response.setClassName(dailyTask.getClassRoom() != null ? dailyTask.getClassRoom().getClassName() : null);
        response.setCreatedByUserId(dailyTask.getCreatedByUser() != null ? dailyTask.getCreatedByUser().getId() : null);
        response.setActive(dailyTask.getActive());
        response.setCreatedAt(dailyTask.getCreatedAt());
        response.setUpdatedAt(dailyTask.getUpdatedAt());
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