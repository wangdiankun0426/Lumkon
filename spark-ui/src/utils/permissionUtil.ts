import store from '@/store/index';

/**
 * 判断当前登录用户是否为组织管理员
 * 按角色类型判断
 * @returns 是否组织管理员
 */
export function isOrgAdmin(): boolean {
    const userInfo = store.getters['user/getUserInfo'];
    if (userInfo === undefined || userInfo === null || userInfo.roleType === undefined || userInfo.roleType === null) {
        return false;
    }
    return (userInfo.roleType & 2) === 2;
}

/**
 * 判断当前登录用户是否为系统管理员
 * 按角色类型判断
 * @returns 是否系统管理员
 */
export function isSysAdmin(): boolean {
    const userInfo = store.getters['user/getUserInfo'];
    if (userInfo === undefined || userInfo === null || userInfo.accountType === undefined || userInfo.accountType === null) {
        return false;
    }
    return userInfo.accountType === 2;
}

/**
 * 判断当前用户是否拥有指定操作权限
 * @param perm 权限串
 * @returns 是否拥有权限
 */
export function checkPermi(perm: string): boolean {
    const permissions = store.getters['permission/permissions'] || [];
    return permissions.includes('*:*:*') || permissions.includes(perm);
}
