package com.dao.task;

import com.dao.common.log.RMSLogService;
import com.dao.task.entity.VehicleTask;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Aspect
@Slf4j
public class TaskSyncAspect {

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Pointcut("@annotation(com.dao.task.TaskSync)")  //表示所有带有AssertOK的注解
	public void point() {
	}

	@Around(value = "point()")
	public void assertAround(ProceedingJoinPoint joinPoint) {


		/*

		以后访问 统一由handler 来调用， handler 来控制taskID

		    LatentTaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask.getVehicleTaskType());
            if (taskHandlerBase != null) {
                LatentSiteMemory latentSiteMemory = latentSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
                taskHandlerBase.cancel(vehicleTask, latentSiteMemory);
            }


		 */

		Class[] parameterTypes = ((MethodSignature) joinPoint.getSignature()).getParameterTypes(); //获取目标方法参数类型
		Object[] args = joinPoint.getArgs();  //获取目标方法的入参
		for (int i = 0; i < args.length; i++) {
			 if(parameterTypes[i].getTypeName().contains("VehicleTask")){
				VehicleTask vehicleTask = (VehicleTask)args[i] ;

				if(vehicleTask==null || vehicleTask.getTaskId()==null) return ;//TODO log

			 	synchronized (vehicleTask.getTaskId()){ // 保证一个任务ID同时只有一个线程执行，解决并发问题
			 		if(rmsLogService != null && rmsLogService.getLog() != null){
						rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]调用[{}]阶段!",vehicleTask.getTaskId(),joinPoint.getSignature().getName());
					}
				    try {
					    joinPoint.proceed();
				    } catch (Throwable throwable) {
					    throwable.printStackTrace();
				    }
			    }
			 	return;
			}

			}
		}


	}