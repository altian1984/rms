package com.dao.util;

import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.TargetAction;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReplaceUtil {

	public static List<String> getParamValue(String line, Map<String, Object> appointTargetMap){
		if(appointTargetMap == null){
			return null;
		}
		if(line.startsWith("@")){
			line = line.replaceFirst("@", "");
			if(line.startsWith("@")){
				line = line.replaceFirst("@", "");
				//TODO 国际化处理流程
			}else{

				// 按指定模式在字符串查找

				String patternParamName = "([\\w|\\-]+)";//字母 数字 下划线 横线 作为变量名

				Pattern r1 = Pattern.compile(patternParamName);

				//TODO 变量处理流程
				String[] keys = line.split("\\.");
				String fieldName;
				String attrName;
				String keyTmp;
				Matcher matcher;
				int index = 0;
				keyTmp = keys[index];   // 第一个是变量的名字，
				matcher = r1.matcher(keyTmp);
				if(matcher.find()){
					fieldName = matcher.group();
					//System.out.println("字段名字： " +fieldName);
					Object o = appointTargetMap.get(fieldName);
					Integer stepIndex = getIndex(keyTmp);
					//当前要求拿的是数组
					if(o != null){
						if(o instanceof List<?>){
							List<?> params = (List<?>)o;
							if(stepIndex != null){
								if(stepIndex.intValue() < params.size()){
									Object param = params.get(stepIndex);
									Object value = param;
									if(keys.length > 1){
										//param是对象
										index = index + 1;
										while (index < keys.length){
											keyTmp = keys[index];
											Object paramValue = getObjectValue(value,keyTmp);
											Integer paramIndex = getIndex(keyTmp);
											if(paramValue instanceof List<?>){
												List<?> paramCodes = (List<?>)paramValue;
												if(paramIndex != null){
													if(paramIndex.intValue() < paramCodes.size()){
														value = paramCodes.get(paramIndex);
														//todo 目前我们的变量只支持到双层结构，多层结构暂不支持
														//判断下
													}
												}else{
													value = paramValue;
												}
											}else{
												value = paramValue;
											}
											index = index + 1;
										}

										if(value instanceof List<?>){
											List<?> paramCodes = (List<?>)value;
											List<String> result = new ArrayList<>();
											for(Object paramCode : paramCodes){
												result.add(String.valueOf(paramCode));
											}
											return result;
										}else{
											return Collections.singletonList(String.valueOf(value));
										}
									}else{
										if(param instanceof List<?>){
											List<String> result = new ArrayList<>();
											for(Object paramCode : (List<?>)param){
												result.add(String.valueOf(paramCode));
											}
											return result;
										}
									}
								}
							}else{
								boolean flag = true;
								List<String> result = new ArrayList<>();
								for(Object param : params){
									if(param instanceof CustomLoadParam){
										flag = false;
										break;
									}else{
										result.add(String.valueOf(param));
									}
								}
								if(flag){
									return result;
								}
							}
						}else{
							if(o instanceof CustomLoadParam){

							}else{
								return Collections.singletonList(String.valueOf(o));
							}
						}
					}
				}
			}
		}
		return null;
	}

	public static Integer getIndex(String keyTmp){
		String patternArrayIndex = "((?<=\\[)\\d+(?=\\]))";//数组的index, 就是[]里面的值
		Pattern r2 = Pattern.compile(patternArrayIndex);
		Matcher matcher = r2.matcher(keyTmp);
		if(matcher.find()){
			String arrayIndex = matcher.group();
			if(arrayIndex!=null){
				//System.out.println("变量是数组，取的index为： " +arrayIndex);
				return Integer.parseInt(arrayIndex);
			}
		}
		return null;
	}

	public static  <T> Object getObjectValue(T t,String param) {
		if(t == null){
			return null;
		}
		if(t instanceof Map){
			Map map = (Map)t;
			return map.get(param);
		}else{
			String firstLetter = param.substring(0,1).toUpperCase();
			String getter = "get"+firstLetter+param.substring(1);
			try {
				Method method = t.getClass().getMethod(getter);
				return method.invoke(t);
			}catch (Exception e){

			}
		}
		return null;
	}

	public static <T> List<T> getListValue(Object o){
		List<T> result = new ArrayList<>();
		if(o != null){
			if(o instanceof List<?>){
				for(Object param : (List<?>)o){
					result.add((T) param);
				}
			}
		}
		return result;
	}

	public static List<String> getActionCodes(Map<String,Object> replaceParam,Map<String,Object> requestParams,Map<String,Object> appointTargetMap,String paramCode){
		List<String> params = null;
		if(replaceParam != null){
			//如果参数需要替换
			params = ReplaceUtil.getParamValue(paramCode,replaceParam);
		}

		if(params == null && appointTargetMap != null){
			params = ReplaceUtil.getParamValue(paramCode,appointTargetMap);
		}

		if(params == null && requestParams != null){
			params = ReplaceUtil.getParamValue(paramCode,requestParams);
		}

		if(!CollectionUtils.isEmpty(params)){
			List<String> result = new ArrayList<>();
			for(String resultCode : params){
				if(resultCode.startsWith("@")){
					List<String> finalValues = getActionCodes(replaceParam, requestParams, appointTargetMap, resultCode);
					if(!CollectionUtils.isEmpty(finalValues)){
						result.addAll(finalValues);
					}
				}else if(!resultCode.equals("null")){
					result.add(resultCode);
				}
			}
			return result;
		}
		return null;
	}

	public static void main( String[] args ){

		CustomLoadParam customLoadParam = new CustomLoadParam();
		customLoadParam.setAngle(200);
		getObjectValue(customLoadParam,"angle");
		String line = "@sys_loads-1[0].from_containers[4]";
		//String line = "@sys_loads-step1";
		System.out.println("变量表达式： " +line);

		if(line==null){
			return;
		}

		if(line.startsWith("@")){
			line = line.replaceFirst("@", "");
			if(line.startsWith("@")){
				line = line.replaceFirst("@", "");
				//TODO 国际化处理流程
			}else{

				// 按指定模式在字符串查找

				String patternParamName = "([\\w|\\-]+)";//字母 数字 下划线 横线 作为变量名
				String patternArrayIndex = "((?<=\\[)\\d+(?=\\]))";//数组的index, 就是[]里面的值
				Pattern r1 = Pattern.compile(patternParamName);
				Pattern r2 = Pattern.compile(patternArrayIndex);
				//TODO 变量处理流程
				String[] keys = line.split("\\.");
				String fieldName;
				String attrName;
				String keyTmp;
				Matcher matcher;

				for(int index=0;index< keys.length;index++){
					if(index ==0){
						keyTmp = keys[index];   // 第一个是变量的名字，
						if( keys.length>1){
							//TODO keys.length 大于1，说明这个是个对象类型，需要初始为对象，找到对应的对象class 来处理，
						}
						matcher = r1.matcher(keyTmp);
						if(matcher.find()){
							fieldName = matcher.group();
							System.out.println("字段名字： " +fieldName);
						}
						matcher = r2.matcher(keyTmp);
						if(matcher.find()){
							String arrayIndex = matcher.group();
							if(arrayIndex!=null){
								System.out.println("变量是数组，取的index为： " +arrayIndex);
								//TODO 取数组值
							}
						}

					}else{
						keyTmp = keys[index];
						matcher = r1.matcher(keyTmp);
						if(matcher.find()){
							attrName = matcher.group();
							System.out.println("对象的属性名字： " +attrName);
						}
						matcher = r2.matcher(keyTmp);
						if(matcher.find()){
							String arrayIndex = matcher.group();
							if(arrayIndex!=null){
								System.out.println("属性是数组，取的index为： " +arrayIndex);
								//TODO 取数组值
							}
						}
					}
				}


			}
		}
	}

	public static String getResourceType(AppointResource targetResource, String stepResourceType, String paramKey, Map<String,Object> replaceParam, Map<String,Object> requestParam, Map<String,Object> appointTargetMap){
		if(targetResource == null){
			return null;
		}
		String modelType = targetResource.getType();
		if(StringUtils.isEmpty(modelType)){
			return null;
		}

		//查找当前节点使用的资源类型
		String type = null;
		if(!modelType.startsWith("@") && paramKey != null){
			type = "@"+stepResourceType;
		}else{
			type = modelType;
		}
		List<String> types = getActionCodes(replaceParam, requestParam, appointTargetMap, type);
		if(!CollectionUtils.isEmpty(types)){
			type = types.get(0);
		}else if(!modelType.startsWith("@")){
			type = modelType;
		}else{
			type = null;
		}
		return type;
	}

	/**
	 * build载具旋转
	 * @param customAction
	 * @param loadAngle
	 * @param param
	 */
	public static void buildLoadAngle(CustomAction customAction,Integer loadAngle,Map<String,Object> param){
		if(loadAngle == null){
			return;
		}
		List<VehicleAction> allActions = new ArrayList<>();
		TargetAction targetAction = customAction.getTargetAction();
		if(targetAction == null){
			return;
		}
		if(!CollectionUtils.isEmpty(targetAction.getFirstActions())){
			allActions.addAll(targetAction.getFirstActions());
		}
		if(!CollectionUtils.isEmpty(targetAction.getAfterFirstActions())){
			allActions.addAll(targetAction.getAfterFirstActions());
		}
		if(!CollectionUtils.isEmpty(targetAction.getBeforeLastActions())){
			allActions.addAll(targetAction.getBeforeLastActions());
		}
		if(!CollectionUtils.isEmpty(targetAction.getLastActions())){
			allActions.addAll(targetAction.getLastActions());
		}
		if(!CollectionUtils.isEmpty(allActions)){
			for(VehicleAction vehicleAction : allActions){
				if(ActionType.LoadTurn.toString().equals(vehicleAction.getActionType()) && !CollectionUtils.isEmpty(vehicleAction.getActionParameters())){
					for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
						if(ParamType.ANGLE.toString().equals(actionParameter.getKey())
								&& !StringUtils.isEmpty(actionParameter.getValue())
								&& actionParameter.getValue().startsWith("@")){
							param.put(actionParameter.getValue().substring(1),loadAngle);
						}
					}
				}
			}
		}
	}

	/**
	 * build任务参数
	 * @param customAction
	 * @param loadCode
	 * @param param
	 * @param siteId
	 */
	public static void buildTaskLoadParams(CustomAction customAction, String loadCode,String loadType, Map<String,Object> param, Map<String,Object> executeParam, Integer siteId){
		if(customAction.getTargetAction() == null){
			return;
		}
		Map<String,AppointResource> appointResourceMap = customAction.getTargetAction().getTarget();
		AppointResource loadResource = appointResourceMap.get(ParamType.LOAD.toString());
		if(loadResource != null && !CollectionUtils.isEmpty(loadResource.getCode())){
			String loadResourceType = ReplaceUtil.getResourceType(loadResource,null,null,null,null,executeParam);

			//判断当前的载具资源是否有@或者就是他自身
			if((loadResourceType == null && loadResource.getType().startsWith("@")) || (loadResourceType != null && loadResourceType.equals(ParamType.LOAD.toString()))){

				AppointResource targetResource = appointResourceMap.get(ParamType.TARGET.toString());
				AppointResource storageResource = appointResourceMap.get(ParamType.STORE.toString());
				String targetResourceType= ReplaceUtil.getResourceType(targetResource,null,null,null,null,executeParam);
				String storageResourceType = ReplaceUtil.getResourceType(storageResource,null,null,null,null,executeParam);

				if((targetResourceType == null && targetResource.getType().startsWith("@")) || (targetResourceType != null && targetResourceType.contains("FROM_"))){
					if(storageResource == null || (storageResourceType == null && storageResource.getType().startsWith("@")) || (storageResourceType != null && storageResourceType.contains("FROM_"))){
						boolean replace = false;
						for(String code : loadResource.getCode()){
							if(code.startsWith("@") && !code.contains(".")){
								if(executeParam == null || executeParam.get(code.substring(1)) == null){
									if(loadResource.getParamType() != null && (loadType == null || loadResource.getParamType().equals(loadType))){
										replace = true;
										param.put(code.substring(1),loadCode);
									}else if(loadResource.getParamType() == null){
										replace = true;
										param.put(code.substring(1),Util.createId(siteId,loadType,loadCode));
									}
								}
							}
						}
						if(replace){
							if(loadResourceType == null && loadResource.getType().startsWith("@")){
								param.put(loadResource.getType().substring(1),ParamType.LOAD.toString());
							}
							if(targetResourceType == null && targetResource.getType().startsWith("@")){
								param.put(targetResource.getType().substring(1),"FROM_"+ParamType.LOAD.toString());
							}
							if(storageResource != null && storageResourceType == null && storageResource.getType().startsWith("@")){
								param.put(storageResource.getType().substring(1),"FROM_"+ParamType.LOAD.toString());
							}
						}
					}
				}
			}
		}
	}

	/**
	 * build任务参数
	 * @param customAction
	 * @param resourceCode
	 * @param params
	 * @param siteId
	 */
	public static boolean buildTaskResourceParams(CustomAction customAction, List<String> resourceCode,String resourceType,
												  Map<String,Object> params, Map<String,Object> executeParam, Integer siteId,boolean build,boolean fetchLoad){
		if(customAction.getTargetAction() != null){
			if(fetchLoad){
				AppointResource loadResource = customAction.getTargetAction().getTarget().get(ParamType.LOAD.toString());
				if(loadResource != null){
					build = replaceResource(customAction.getTargetAction().getTarget(), resourceCode,resourceType,params,executeParam);
				}
			}else{
				build = replaceResource(customAction.getTargetAction().getTarget(), resourceCode,resourceType,params,executeParam);
			}
		}
		return build;
	}

	private static boolean replaceResource(Map<String,AppointResource> appointResourceMap,List<String> resourceCodes,String resourceType,Map<String,Object> params,Map<String,Object> executeParam){
		boolean build = false;
		String paramType = null;
		if(resourceType.contains(ParamType.STORE.toString())){
			paramType = ParamType.STORE.toString();
		}else if(resourceType.contains(ParamType.LOAD.toString())){
			paramType = ParamType.LOAD.toString();
		}else{
			paramType = ParamType.TARGET.toString();
		}
		if(appointResourceMap.get(paramType) == null){
			return build;
		}
		build = true;
		Map<String,Object> actualParams = new HashMap<>();
		for(Map.Entry<String,AppointResource> appointResourceEntry : appointResourceMap.entrySet()){
			AppointResource appointResource = appointResourceEntry.getValue();
			if(appointResource == null){
				continue;
			}
			String paramResourceType = getResourceType(appointResource,null,null,null,executeParam,params);
			String key = appointResourceEntry.getKey();
			if(key.equals(paramType)){
				if((paramResourceType == null && appointResource.getType().startsWith("@")) || resourceType.equals(paramResourceType)){
					boolean replace = false;
					for(String code : appointResource.getCode()){
						if(code.startsWith("@")){
							if(executeParam == null || executeParam.get(code.substring(1)) == null){
								replace = true;
								actualParams.put(code.substring(1),resourceCodes);
								break;
							}
						}
					}
					if(replace){
						if(paramResourceType == null && appointResource.getType().startsWith("@")){
							actualParams.put(appointResource.getType().substring(1),resourceType);
						}
					}else{
						build = false;
						break;
					}
				}else{
					build = false;
					break;
				}
			}else{
				if((paramResourceType == null && appointResource.getType().startsWith("@")) || (paramResourceType != null && paramResourceType.contains(paramType))){
					if(paramResourceType == null && appointResource.getType().startsWith("@")){
						actualParams.put(appointResource.getType().substring(1),"FROM_"+paramType);
					}
				}else{
					build = false;
					break;
				}
			}
		}
		if(build){
			params.putAll(actualParams);
		}
		return build;
	}

	public static String getStepActionParamKey(CustomTask customTask, String actionCode){
		String paramKey = null;
		if(customTask.getCustomActions() != null && customTask.getCustomActions().get(actionCode) != null){
			paramKey = customTask.getCustomActions().get(actionCode).getStep();
		}else if(customTask.getCustomWaits() != null && customTask.getCustomWaits().get(actionCode) != null){
			paramKey = customTask.getCustomWaits().get(actionCode).getStep();
		}
		return paramKey;
	}

	public static String getStepActionParamKey(CustomTask customTask, int step){
		String actionCode = customTask.getActionCodes().get(step);
		return getStepActionParamKey(customTask,actionCode);
	}
}
