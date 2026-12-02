package com.dao.program;

import java.util.List;

public interface NashornParamsAndMethodService {

    List<SupportParam> getParams();

    List<SupportMethod> getMethods();

    ParamAndMethodDTO getParamAndMethod();
}
