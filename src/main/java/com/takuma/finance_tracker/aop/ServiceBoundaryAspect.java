package com.takuma.finance_tracker.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ServiceBoundaryAspect {

	private static final Logger log = LoggerFactory.getLogger(ServiceBoundaryAspect.class);

	@Around("execution(public * com.takuma.finance_tracker.service.impl..*(..))")
	public Object logServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
		String method = joinPoint.getSignature().toShortString();
		long start = System.nanoTime();
		try {
			return joinPoint.proceed();
		}
		catch (Throwable throwable) {
			log.warn("Service {} failed in {} ms: {}", method, elapsedMs(start), throwable.getClass().getSimpleName());
			throw throwable;
		}
		finally {
			log.debug("Service {} finished in {} ms", method, elapsedMs(start));
		}
	}

	private long elapsedMs(long start) {
		return (System.nanoTime() - start) / 1_000_000;
	}

}
