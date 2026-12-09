/* ============================================================
   DevLog — validation.js
   Client-side validation logic.
   Pure functions — no DOM coupling beyond error helpers.
   Separated from interactions.js per Phase 1 requirement.
   ============================================================ */

var DevLog = DevLog || {};

DevLog.validation = (function () {
  'use strict';

  var EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  /**
   * Validate an email address.
   * @param {string} email
   * @return {boolean}
   */
  function isValidEmail(email) {
    if (!email || typeof email !== 'string') return false;
    return EMAIL_RE.test(email.trim());
  }

  /**
   * Validate a password (min 6 chars).
   * @param {string} pw
   * @return {boolean}
   */
  function isValidPassword(pw) {
    return typeof pw === 'string' && pw.length >= 6;
  }

  /**
   * Validate a platform handle/username.
   * Must be non-empty, no spaces, reasonable length.
   * @param {string} handle
   * @return {boolean}
   */
  function isValidHandle(handle) {
    if (!handle || typeof handle !== 'string') return false;
    var trimmed = handle.trim();
    if (trimmed.length === 0 || trimmed.length > 100) return false;
    if (/\s/.test(trimmed)) return false;
    return true;
  }

  /**
   * Check if a date string (YYYY-MM-DD) is in the future.
   * @param {string} dateStr
   * @return {boolean}
   */
  function isFutureDate(dateStr) {
    if (!dateStr) return false;
    var input = new Date(dateStr + 'T23:59:59');
    var now = new Date();
    return input > now;
  }

  /**
   * Validate a positive integer or zero.
   * @param {*} val
   * @return {boolean}
   */
  function isNonNegInt(val) {
    var n = parseInt(val, 10);
    return !isNaN(n) && n >= 0 && String(n) === String(val).trim();
  }

  /**
   * Validate a positive number (can be > 0, used for minutes).
   * @param {*} val
   * @param {number} max
   * @return {boolean}
   */
  function isPositiveNumber(val, max) {
    var n = parseFloat(val);
    if (isNaN(n) || n < 0) return false;
    if (max !== undefined && n > max) return false;
    return true;
  }

  /**
   * Remove all .error classes and .visible from .field-error within a form.
   * @param {HTMLElement} formEl
   */
  function clearErrors(formEl) {
    $(formEl).find('.error').removeClass('error');
    $(formEl).find('.field-error').removeClass('visible');
  }

  return {
    isValidEmail: isValidEmail,
    isValidPassword: isValidPassword,
    isValidHandle: isValidHandle,
    isFutureDate: isFutureDate,
    isNonNegInt: isNonNegInt,
    isPositiveNumber: isPositiveNumber,
    clearErrors: clearErrors
  };
})();
