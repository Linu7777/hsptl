package service;

import model.CareTaskView;
import model.User;
import model.VisitSummaryView;
import repository.WorkflowRepository;

import java.util.List;

public class WorkflowService {

    private final WorkflowRepository workflowRepository;

    public WorkflowService() {
        this.workflowRepository = new WorkflowRepository();
    }

    public List<CareTaskView> getOpenTasksForRole(User user) {
        return workflowRepository.findOpenTasksForRole(user.getRole().name());
    }

    public List<VisitSummaryView> getRecentVisits(int limit) {
        return workflowRepository.findRecentVisits(limit);
    }

    public int getPendingCount(User user) {
        return workflowRepository.countPendingByRole(user.getRole().name());
    }

    public int getInProgressCount(User user) {
        return workflowRepository.countInProgressByRole(user.getRole().name());
    }

    public int getCompletedTodayCount(User user) {
        return workflowRepository.countCompletedTodayForUser(user.getRole().name(), user.getId());
    }

    public boolean claimTask(int taskId, User user) {
        return workflowRepository.claimTask(taskId, user.getRole().name(), user.getId());
    }

    public boolean startTask(int taskId, User user) {
        return workflowRepository.startTask(taskId, user.getId());
    }

    public boolean completeTask(int taskId, User user, String completionNotes) {
        return workflowRepository.completeTask(taskId, user.getId(), completionNotes);
    }
}
