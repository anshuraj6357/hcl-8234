import { X } from 'lucide-react';
import { useDispatch, useSelector } from 'react-redux';
import { dismissToast } from '../store/appSlice';

export default function ToastStack() {
  const dispatch = useDispatch();
  const toasts = useSelector((state) => state.app.toasts);

  if (toasts.length === 0) return null;

  return (
    <div className="toast-stack" role="status" aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`toast toast-${t.type}`}>
          <span>{t.message}</span>
          <button
            type="button"
            className="btn-ghost"
            style={{ color: '#fff', padding: 2 }}
            onClick={() => dispatch(dismissToast(t.id))}
            aria-label="Dismiss notification"
          >
            <X size={14} />
          </button>
        </div>
      ))}
    </div>
  );
}
